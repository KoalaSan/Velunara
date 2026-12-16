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
}
