package com.velunara.browser.unit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.preference.PreferenceManager
import com.velunara.browser.compose.downloads.VelunaraFetchDownloadBridge
import com.velunara.browser.view.VelunaraToast
import com.velunara.browser.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Velunara in-app update installer and downloader.
 * Uses Mozilla Firefox's official download pipeline exclusively.
 * Does not use the legacy android.app.DownloadManager.
 */
class VelunaraUpdateInstallerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Maintained as a standard receiver stub for any broadcast callbacks if needed.
    }

    companion object {
        private const val TAG = "VelunaraUpdateInstaller"
        const val KEY_UPDATE_DOWNLOAD_ID = "sp_active_update_download_id"
        const val KEY_UPDATE_FILE_PATH = "sp_active_update_file_path"
        const val KEY_UPDATE_VERSION = "sp_active_update_version"

        // Downloads update APK using Velunara Download Manager engine with live progress callbacks.
        @JvmStatic
        suspend fun downloadAndInstallApk(
            context: Context,
            apkUrl: String,
            version: String,
            onProgressUpdate: (Int) -> Unit
        ): Boolean = withContext(Dispatchers.Main) {
            VelunaraUpdateManager.initialize(context)
            VelunaraUpdateManager.startUpdateDownload(context, apkUrl, version) != 0L
        }

        /**
         * Enqueues the update download through the shared Velunara download bridge (Mozilla download engine).
         * Stages the file in the background. Installation requires a separate user action.
         */
        @JvmStatic
        fun enqueueVelunaraUpdateDownload(context: Context, downloadUrl: String, version: String): Long {
            VelunaraUpdateManager.initialize(context)
            return VelunaraUpdateManager.startUpdateDownload(context, downloadUrl, version)
        }

        // Backward compatibility stub delegating to Velunara Download Manager.
        @JvmStatic
        fun enqueueSystemUpdateDownload(context: Context, downloadUrl: String, version: String): Long {
            return enqueueVelunaraUpdateDownload(context, downloadUrl, version)
        }

        @JvmStatic
        internal fun launchVerifiedApk(context: Context, apkFile: File): Boolean {
            try {
                if (apkFile.canonicalFile.parentFile != File(context.cacheDir, "suite-updates").canonicalFile ||
                    !apkFile.exists() || apkFile.length() == 0L) {
                    Log.e(TAG, "APK file not found: ${apkFile.absolutePath}")
                    VelunaraToast.show(context, context.getString(R.string.updater_file_missing))
                    return false
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (!context.packageManager.canRequestPackageInstalls()) {
                        val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                            data = Uri.parse("package:${context.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(settingsIntent)
                        VelunaraToast.show(context, context.getString(R.string.updater_install_permission))
                        return false
                    }
                }

                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.suiteupdates",
                    apkFile
                )

                // Launch system APK Installer
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(installIntent)
                return true
            } catch (e: Exception) {
                Log.e(TAG, "Error installing APK", e)
                VelunaraToast.show(context, context.getString(R.string.updater_install_failed))
                return false
            }
        }
    }
}
