package com.velunara.browser.unit

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** Validates the actual bytes and current signing certificate, not the release filename. */
internal object VelunaraUpdateVerifier {
    const val PACKAGE = "es.koalasan.velunara"
    data class Expected(val version: String, val url: String, val digest: String, val size: Long)
    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): List<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures?.map { digest(it.toByteArray()) }.orEmpty()
    }
    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    /** Copy out of shared Downloads before parsing/installation; install receives only private immutable bytes. */
    @Suppress("DEPRECATION")
    fun verifyAndCopy(context: Context, source: File, expected: Expected): File {
        require(context.packageName == PACKAGE && VelunaraReleasePolicy.validDigest(expected.digest))
        require(VelunaraReleasePolicy.isOfficialApkUrl(expected.url, com.velunara.browser.util.VelunaraOfficialLinks.REPOSITORY_SLUG))
        require(expected.size in 1..VelunaraReleasePolicy.MAX_APK_BYTES && source.length() == expected.size)
        val root = File(context.cacheDir, "suite-updates").apply { mkdirs() }
        val candidate = File(root, "${UUID.randomUUID()}.apk")
        try {
            val sha = MessageDigest.getInstance("SHA-256")
            var count = 0L
            source.inputStream().use { input ->
                candidate.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        count += n
                        require(count <= expected.size)
                        sha.update(buffer, 0, n)
                        output.write(buffer, 0, n)
                    }
                }
            }
            require(count == expected.size && "sha256:" + sha.digest().joinToString("") { "%02x".format(it) } == expected.digest)
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
            val installed = pm.getPackageInfo(context.packageName, flags)
            val incoming = pm.getPackageArchiveInfo(candidate.absolutePath, flags) ?: error("Invalid APK")
            require(VelunaraReleasePolicy.validArchive(PACKAGE, installed.packageName, incoming.packageName,
                versionCode(installed), versionCode(incoming), expected.version, incoming.versionName.orEmpty(),
                signers(installed), signers(incoming)))
            return candidate
        } catch (e: Exception) {
            candidate.delete()
            throw e
        }
    }
}
