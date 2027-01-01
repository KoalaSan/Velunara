package com.velunara.browser.unit

import org.junit.Assert.*
import org.junit.Test

class VelunaraReleasePolicyTest {
    private val repo = "KoalaSan/Velunara"
    private fun asset(name: String) = VelunaraReleasePolicy.Asset(name, "https://github.com/$repo/releases/download/v1.2.21/$name")

    @Test fun comparesNumericVersionsWithoutLexicalOrOverflowErrors() {
        assertTrue(VelunaraReleasePolicy.isNewer("v1.2.10", "1.2.9"))
        assertFalse(VelunaraReleasePolicy.isNewer("1.2.8", "1.2.20"))
        assertFalse(VelunaraReleasePolicy.isNewer("V1.2.0", "1.2"))
        assertTrue(VelunaraReleasePolicy.isNewer("1.99999999999999999999999", "1.9999999999999999999999"))
    }

    @Test fun stableSupersedesItsPrereleaseButNotTheReverse() {
        assertTrue(VelunaraReleasePolicy.isNewer("1.2.21", "1.2.21-test.2"))
        assertFalse(VelunaraReleasePolicy.isNewer("1.2.21-test.2", "1.2.21"))
        assertTrue(VelunaraReleasePolicy.isNewer("1.2.22-beta.1", "1.2.21"))
        assertTrue(VelunaraReleasePolicy.isPreRelease("v1.2.21-test.2"))
        assertFalse(VelunaraReleasePolicy.isPreRelease("1.2.21"))
    }

    @Test fun comparesPrereleaseNumbersAndIgnoresBuildMetadata() {
        assertTrue(VelunaraReleasePolicy.isNewer("1.2.21-test.10", "1.2.21-test.2"))
        assertTrue(VelunaraReleasePolicy.isNewer("1.2.21-rc.1", "1.2.21-beta.9"))
        assertFalse(VelunaraReleasePolicy.isNewer("1.2.21+build.9", "1.2.21+build.1"))
    }

    @Test fun invalidReleaseTagsCannotBecomeUpdates() {
        for (invalid in listOf("", "latest", "1.bad.3", "1.2.3/evil", "1..2")) {
            assertFalse(invalid, VelunaraReleasePolicy.isValidVersion(invalid))
            assertFalse(invalid, VelunaraReleasePolicy.isNewer(invalid, "1.0"))
        }
        assertFalse(VelunaraReleasePolicy.isNewer("2.0", null))
    }

    @Test fun selectsDeviceAbiRegardlessOfAssetOrderOrExtensionCase() {
        val arm = asset("Velunara-arm64-v8a.APK")
        val x86 = asset("Velunara-x86_64-debug.apk")
        assertEquals(arm.url, VelunaraReleasePolicy.selectApk(listOf(x86, arm), listOf("arm64-v8a", "armeabi-v7a"), repo))
    }

    @Test fun universalIsTheOnlyFallbackForUnsupportedArchitecture() {
        val x86 = asset("Velunara-x86_64-debug.apk")
        val universal = asset("Velunara-universal.apk")
        assertEquals("", VelunaraReleasePolicy.selectApk(listOf(x86), listOf("arm64-v8a"), repo))
        assertEquals(universal.url, VelunaraReleasePolicy.selectApk(listOf(x86, universal), listOf("arm64-v8a"), repo))
        assertEquals("", VelunaraReleasePolicy.selectApk(listOf(x86), listOf("x86"), repo))
    }

    @Test fun onlyOfficialHttpsReleaseApksCanBeDownloaded() {
        assertTrue(VelunaraReleasePolicy.isOfficialApkUrl(asset("app-arm64-v8a.apk").url, repo))
        for (url in listOf(
            "http://github.com/$repo/releases/download/v1/app.apk",
            "https://github.com.evil.test/$repo/releases/download/v1/app.apk",
            "https://github.com/Other/Browser/releases/download/v1/app.apk",
            "https://github.com/$repo/releases/latest",
            "https://user@github.com/$repo/releases/download/v1/app.apk",
            "https://github.com/$repo/releases/download/v1/../app.apk"
        )) assertFalse(url, VelunaraReleasePolicy.isOfficialApkUrl(url, repo))
    }

    @Test fun requiresUploadedDigestSizeAndExactTagAssetName() {
        val tag = "v1.2.22"
        val name = "Velunara-arm64-v8a.apk"
        val valid = VelunaraReleasePolicy.Asset(name, "https://github.com/$repo/releases/download/$tag/$name", "sha256:" + "ab".repeat(32), 238_000_000, "uploaded")
        assertEquals(valid, VelunaraReleasePolicy.selectVerifiedApk(listOf(valid), listOf("arm64-v8a"), repo, tag))
        for (invalid in listOf(valid.copy(digest = ""), valid.copy(digest = "sha256:bad"), valid.copy(size = 0), valid.copy(size = Long.MAX_VALUE),
            valid.copy(state = "starter"), valid.copy(url = valid.url.replace(tag, "v1.2.23")),
            valid.copy(url = valid.url + "?token=bad"), valid.copy(name = "other.apk"))) {
            assertNull(VelunaraReleasePolicy.selectVerifiedApk(listOf(invalid), listOf("arm64-v8a"), repo, tag))
        }
        assertNull(VelunaraReleasePolicy.selectVerifiedApk(listOf(valid, valid), listOf("arm64-v8a"), repo, tag))
    }

    @Test fun restrictsEveryRedirectToOfficialReleaseCdn() {
        val original = asset("Velunara-arm64-v8a.apk").url
        assertTrue(VelunaraReleasePolicy.trustedTransferUrl(original, original, repo))
        assertTrue(VelunaraReleasePolicy.trustedTransferUrl("https://release-assets.githubusercontent.com/github-production-release-asset/a?sig=123", original, repo))
        for (url in listOf("https://evil.test/file.apk", "http://release-assets.githubusercontent.com/file.apk",
            "https://release-assets.githubusercontent.com.evil.test/file.apk",
            "https://user@release-assets.githubusercontent.com/file.apk",
            "https://github.com/$repo/releases/download/v1.2.22/other.apk")) {
            assertFalse(VelunaraReleasePolicy.trustedTransferUrl(url, original, repo))
        }
    }

    @Test fun requiresActualNewerCodePackageVersionAndSameCurrentSigners() {
        val p = "es.koalasan.velunara"
        val s = listOf("cert-a")
        assertTrue(VelunaraReleasePolicy.validArchive(p, p, p, 45, 46, "v1.2.23", "1.2.23", s, s))
        assertFalse(VelunaraReleasePolicy.validArchive(p, p, "com.velunara.browser", 45, 46, "v1.2.23", "1.2.23", s, s))
        assertFalse(VelunaraReleasePolicy.validArchive(p, p, p, 45, 45, "v1.2.23", "1.2.23", s, s))
        assertFalse(VelunaraReleasePolicy.validArchive(p, p, p, 45, 46, "v1.2.23", "1.2.24", s, s))
        assertFalse(VelunaraReleasePolicy.validArchive(p, p, p, 45, 46, "v1.2.23", "1.2.23", s, listOf("cert-b")))
        assertFalse(VelunaraReleasePolicy.validArchive(p, p, p, 45, 46, "v1.2.23", "1.2.23", emptyList(), emptyList()))
        assertTrue(VelunaraReleasePolicy.sameSigners(listOf("a", "b"), listOf("b", "a")))
        assertFalse(VelunaraReleasePolicy.sameSigners(listOf("a", "b"), listOf("a", "a")))
    }
}
