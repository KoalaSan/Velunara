package com.velunara.browser.unit

import java.net.URI
import java.util.Locale

/** Pure release rules shared by update discovery, staging and installation. */
internal object VelunaraReleasePolicy {
    private val versionPattern = Regex("^[vV]?(\\d+(?:\\.\\d+)*)(?:-([0-9A-Za-z-]+(?:[._][0-9A-Za-z-]+)*))?(?:\\+[0-9A-Za-z.-]+)?$")
    private data class Version(val core: List<String>, val pre: List<String>)
    data class Asset(val name: String, val url: String, val digest: String = "", val size: Long = 0, val state: String = "")
    const val MAX_APK_BYTES = 512L * 1024 * 1024
    private val digestPattern = Regex("^sha256:[0-9a-f]{64}$")
    private val assetPattern = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,180}[.][aA][pP][kK]")
    fun validDigest(value: String): Boolean = digestPattern.matches(value)
    fun validAsset(asset: Asset, tag: String, repositorySlug: String): Boolean =
        isValidVersion(tag) && assetPattern.matches(asset.name) &&
            asset.url == "https://github.com/$repositorySlug/releases/download/$tag/${asset.name}" &&
            isOfficialApkUrl(asset.url, repositorySlug) && validDigest(asset.digest) &&
            asset.size in 1..MAX_APK_BYTES && asset.state == "uploaded"

    /** Only the exact release APK and GitHub's release CDN may serve updater bytes. */
    fun trustedTransferUrl(url: String, original: String, repositorySlug: String): Boolean = runCatching {
        if (!isOfficialApkUrl(original, repositorySlug)) return@runCatching false
        if (url == original) return@runCatching true
        val uri = URI(url)
        uri.scheme == "https" && uri.host in setOf("release-assets.githubusercontent.com", "objects.githubusercontent.com") &&
            uri.rawUserInfo == null && uri.port == -1 && uri.fragment == null && uri.rawPath.startsWith("/")
    }.getOrDefault(false)

    fun sameSigners(installed: List<String>, candidate: List<String>): Boolean =
        installed.isNotEmpty() && candidate.size == installed.size &&
            installed.distinct().size == installed.size && installed.toSet() == candidate.toSet()

    fun validArchive(expectedPackage: String, installedPackage: String, actualPackage: String,
                     installedCode: Long, actualCode: Long, expectedVersion: String, actualVersion: String,
                     installedSigners: List<String>, candidateSigners: List<String>): Boolean =
        expectedPackage == installedPackage && actualPackage == installedPackage &&
            actualCode > installedCode && canonicalVersion(expectedVersion) == canonicalVersion(actualVersion) &&
            sameSigners(installedSigners, candidateSigners)


    fun canonicalVersion(raw: String?): String = raw.orEmpty().trim().removePrefix("v").removePrefix("V")

    private fun parse(raw: String?): Version? {
        val match = versionPattern.matchEntire(raw?.trim() ?: return null) ?: return null
        return Version(match.groupValues[1].split('.'), match.groupValues[2]
            .takeIf { it.isNotEmpty() }?.lowercase(Locale.ROOT)?.split('.', '_').orEmpty())
    }

    private fun compareNumber(left: String, right: String): Int {
        val a = left.trimStart('0').ifEmpty { "0" }
        val b = right.trimStart('0').ifEmpty { "0" }
        return a.length.compareTo(b.length).takeIf { it != 0 } ?: a.compareTo(b)
    }

    fun isPreRelease(raw: String?): Boolean = parse(raw)?.pre?.isNotEmpty() == true
    fun isValidVersion(raw: String?): Boolean = parse(raw) != null

    fun isNewer(latest: String?, current: String?): Boolean {
        val a = parse(latest) ?: return false
        val b = parse(current) ?: return false
        for (i in 0 until maxOf(a.core.size, b.core.size)) {
            val comparison = compareNumber(a.core.getOrElse(i) { "0" }, b.core.getOrElse(i) { "0" })
            if (comparison != 0) return comparison > 0
        }
        if (a.pre.isEmpty() || b.pre.isEmpty()) return a.pre.isEmpty() && b.pre.isNotEmpty()
        for (i in 0 until minOf(a.pre.size, b.pre.size)) {
            val left = a.pre[i]
            val right = b.pre[i]
            val leftNumeric = left.all(Char::isDigit)
            val rightNumeric = right.all(Char::isDigit)
            val comparison = when {
                leftNumeric && rightNumeric -> compareNumber(left, right)
                leftNumeric != rightNumeric -> if (leftNumeric) -1 else 1
                else -> left.compareTo(right)
            }
            if (comparison != 0) return comparison > 0
        }
        return a.pre.size > b.pre.size
    }

    fun isOfficialApkUrl(url: String, repositorySlug: String): Boolean = runCatching {
        val uri = URI(url)
        uri.scheme.equals("https", true) && uri.host.equals("github.com", true) &&
            uri.userInfo == null && (uri.port == -1 || uri.port == 443) &&
            uri.path.startsWith("/$repositorySlug/releases/download/", ignoreCase = true) &&
            uri.path.endsWith(".apk", ignoreCase = true) && uri.fragment == null && uri.rawQuery == null &&
            uri.rawPath == uri.path &&
            uri.normalize().path == uri.path
    }.getOrDefault(false)

    fun selectVerifiedApk(assets: List<Asset>, supportedAbis: List<String>, repositorySlug: String, tag: String): Asset? {
        val valid = assets.filter { validAsset(it, tag, repositorySlug) }
        val url = selectApk(valid, supportedAbis, repositorySlug)
        return valid.singleOrNull { it.url == url }
    }

    fun selectApk(assets: List<Asset>, supportedAbis: List<String>, repositorySlug: String): String {
        val knownAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        fun hasToken(name: String, token: String): Boolean =
            Regex("(?<![a-z0-9_])${Regex.escape(token)}(?![a-z0-9_])").containsMatchIn(name)
        return assets.asSequence()
            .filter { it.name.endsWith(".apk", true) && isOfficialApkUrl(it.url, repositorySlug) }
            .mapNotNull { asset ->
                val name = asset.name.lowercase(Locale.ROOT)
                val abi = knownAbis.firstOrNull { hasToken(name, it) }
                val rank = if (abi != null) supportedAbis.indexOf(abi).takeIf { it >= 0 }
                    else if (hasToken(name, "universal")) supportedAbis.size else null
                rank?.let { it to asset.url }
            }
            .minByOrNull { it.first }?.second.orEmpty()
    }
}
