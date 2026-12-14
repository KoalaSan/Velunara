package com.velunara.browser.unit

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import androidx.preference.PreferenceManager
import com.velunara.browser.BuildConfig
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.ui.components.VelunaraUpdateInfo
import com.velunara.browser.ui.components.VelunaraUpdateSheetBridge
import com.velunara.browser.update.VelunaraPlayUpdateManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// Velunara Browser Update Engine with Material 3 Expressive UI. Strictly tracks and notifies the user only when a newer update version is available.
object VelunaraUpdateUtils {

    private const val TAG = "VelunaraUpdateUtils"
    // Release source comes from the single official-links configuration. While no verified
    // source exists, the updater is disabled and performs no network request at all.
    private val GITHUB_RELEASES_LIST_API: String
        get() = com.velunara.browser.util.VelunaraOfficialLinks.RELEASES_URL?.let { "$it?per_page=30" }.orEmpty()
    const val PREF_KEY_PRERELEASE_ENABLED = "sp_update_prerelease_enabled"
    private val GITHUB_RELEASES_PAGE: String
        get() = com.velunara.browser.util.VelunaraOfficialLinks.RELEASES_PAGE_URL.orEmpty()
    private const val PREF_KEY_LAST_CHECK_TIME = "sp_update_last_check_timestamp"
    private const val PREF_KEY_SKIP_VERSION = "sp_update_skipped_version"
    private const val PREF_KEY_LAST_NOTIFIED_VERSION = "sp_update_last_notified_version"

    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @JvmStatic
    fun checkForUpdates(activity: Activity?, isLaunchCheck: Boolean) {
        checkForUpdates(activity, isLaunchCheck, null)
    }

    @JvmStatic
    fun checkForUpdates(activity: Activity?, isLaunchCheck: Boolean, onComplete: Runnable?) {
        if (activity == null || activity.isFinishing) {
            onComplete?.run()
            return
        }

        // Safety gate: no update check without a verified, authorized release source.
        if (!com.velunara.browser.util.VelunaraOfficialLinks.UPDATER_ENABLED) {
            onComplete?.run()
            return
        }

        if (BuildConfig.IS_PLAY_STORE_BUILD) {
            if (activity is ComponentActivity) {
                VelunaraPlayUpdateManager.getInstance(activity)
                    .checkForUpdates(activity, isLaunchCheck)
            }
            onComplete?.run()
            return
        }

        val context = activity.applicationContext
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        if (isLaunchCheck && !sp.getBoolean("sp_check_update_on_launch", true)) {
            onComplete?.run()
            return
        }

        // Track last check timestamp
        sp.edit().putLong(PREF_KEY_LAST_CHECK_TIME, System.currentTimeMillis()).apply()

        executor.execute {
            try {
                val currentVersion = getAppVersion(activity)
                val includePreReleases = sp.getBoolean(PREF_KEY_PRERELEASE_ENABLED, false)
                val json = fetchLatestReleaseJson(currentVersion, includePreReleases)
                if (json != null) {
                    val latestTag = json.optString("tag_name", currentVersion)
                    val releaseNotes = json.optString(
                        "body",
                        "Performance polish, security enhancements, and stability improvements."
                    )

                    var apkDownloadUrl = json.optString("html_url", GITHUB_RELEASES_PAGE)
                    val assets = json.optJSONArray("assets")
                    if (assets != null && assets.length() > 0) {
                        var abiUrl: String? = null
                        var abiRank = Int.MAX_VALUE
                        var universalUrl: String? = null
                        var fallbackApkUrl: String? = null
                        val abis = Build.SUPPORTED_ABIS
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            val assetName = asset.optString("name", "")
                            if (!assetName.endsWith(".apk")) continue
                            val downloadUrl = asset.optString("browser_download_url", "")
                            if (downloadUrl.isEmpty()) continue
                            val lower = assetName.lowercase()
                            if (lower.contains("universal")) {
                                if (universalUrl == null) universalUrl = downloadUrl
                                continue
                            }
                            if (abis != null) {
                                for (a in 0 until Math.min(abis.size, abiRank)) {
                                    if (lower.contains("-" + abis[a].lowercase() + "-")) {
                                        abiUrl = downloadUrl
                                        abiRank = a
                                        break
                                    }
                                }
                            }
                            if (fallbackApkUrl == null) fallbackApkUrl = downloadUrl
                        }
                        if (abiUrl != null) {
                            apkDownloadUrl = abiUrl
                        } else if (universalUrl != null) {
                            apkDownloadUrl = universalUrl
                        } else if (fallbackApkUrl != null) {
                            apkDownloadUrl = fallbackApkUrl
                        }
                    }
                    // Never pass the release HTML page to the download engine. If a release has
                    // no compatible APK, the sheet still opens its GitHub page for a manual
                    // download instead of saving an HTML document as an APK.
                    val finalDownloadUrl = apkDownloadUrl.takeIf {
                        it.endsWith(".apk", ignoreCase = true)
                    }.orEmpty()

                    val isNextUpdateAvailable = isNewerVersion(latestTag, currentVersion)
                    val skippedVersion = sp.getString(PREF_KEY_SKIP_VERSION, "") ?: ""
                    val isSkipped = isLaunchCheck && latestTag.equals(skippedVersion, ignoreCase = true)

                    if (isNextUpdateAvailable && !isSkipped) {
                        val lastNotified = sp.getString(PREF_KEY_LAST_NOTIFIED_VERSION, "")
                        if (!latestTag.equals(lastNotified, ignoreCase = true)) {
                            sendUpdateNotification(context, latestTag, finalDownloadUrl)
                            sp.edit().putString(PREF_KEY_LAST_NOTIFIED_VERSION, latestTag).apply()
                        }
                    }

                    activity.runOnUiThread {
                        onComplete?.run()
                        if (activity.isFinishing) return@runOnUiThread

                        if (activity is ComponentActivity) {
                            if (isNextUpdateAvailable && !isSkipped) {
                                VelunaraUpdateSheetBridge.showUpdateSheet(
                                    activity,
                                    VelunaraUpdateInfo(
                                        latestTag,
                                        context.getString(R.string.updater_current_version_desc),
                                        finalDownloadUrl,
                                        GITHUB_RELEASES_PAGE,
                                        true
                                    )
                                )
                            } else if (!isLaunchCheck) {
                                VelunaraUpdateSheetBridge.showUpdateSheet(
                                    activity,
                                    VelunaraUpdateInfo(
                                        currentVersion,
                                        releaseNotes,
                                        finalDownloadUrl,
                                        GITHUB_RELEASES_PAGE,
                                        false
                                    )
                                )
                            }
                        }
                    }
                } else if (!isLaunchCheck) {
                    activity.runOnUiThread {
                        onComplete?.run()
                        if (activity is ComponentActivity) {
                            VelunaraUpdateSheetBridge.showUpdateSheet(
                                activity,
                                VelunaraUpdateInfo(
                                    getAppVersion(activity),
                                    activity.getString(R.string.updater_current_version_desc),
                                    "",
                                    GITHUB_RELEASES_PAGE,
                                    false
                                )
                            )
                        }
                    }
                } else {
                    if (onComplete != null) activity.runOnUiThread(onComplete)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking for updates", e)
                activity.runOnUiThread {
                    onComplete?.run()
                    if (!isLaunchCheck && activity is ComponentActivity) {
                        VelunaraUpdateSheetBridge.showUpdateSheet(
                            activity,
                            VelunaraUpdateInfo(
                                getAppVersion(activity),
                                activity.getString(R.string.updater_current_version_desc),
                                "",
                                GITHUB_RELEASES_PAGE,
                                false
                            )
                        )
                    }
                }
            }
        }
    }

    @JvmStatic
    fun sendUpdateNotification(context: Context?, latestTag: String, downloadUrl: String) {
        if (context == null) return
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "velunara_updates_channel"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "App Updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications for new Velunara Browser updates and releases"
                }
                nm.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                action = "com.velunara.browser.action.SHOW_UPDATE"
                putExtra("update_version", latestTag)
                putExtra("update_url", downloadUrl)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                9901,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(context.getString(R.string.update_notification_title, latestTag))
                .setContentText(context.getString(R.string.update_notification_text))
                .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.update_notification_text)))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            nm.notify(9901, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Error posting update notification", e)
        }
    }

    private fun getAppVersion(activity: Activity): String {
        return try {
            val pInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)
            "v" + pInfo.versionName
        } catch (_: Exception) {
            "v1.0.2"
        }
    }

    private fun fetchLatestReleaseJson(currentVersion: String, includePreReleases: Boolean): JSONObject? {
        try {
            val conn = URL(GITHUB_RELEASES_LIST_API).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.useCaches = false
            conn.setRequestProperty("Accept", "application/vnd.github.v3+json")
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.setRequestProperty("Pragma", "no-cache")
            conn.setRequestProperty("User-Agent", "VelunaraBrowserApp/$currentVersion")
            if (conn.responseCode != 200) return null

            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(text)
            var best: JSONObject? = null
            var bestTag = ""
            for (i in 0 until array.length()) {
                val rel = array.getJSONObject(i)
                if (rel.optBoolean("draft", false)) continue
                val tag = rel.optString("tag_name", "")
                if (tag.isEmpty()) continue
                val isPre = rel.optBoolean("prerelease", false) || isPreReleaseVersion(tag)
                if (isPre && !includePreReleases) continue
                if (best == null || isNewerVersion(tag, bestTag)) {
                    best = rel
                    bestTag = tag
                }
            }
            return best
        } catch (_: Exception) {}
        return null
    }

    // Velunara versioning: a release is stable unless its tag carries a pre-release marker
    // (-alpha, -beta, -rc, -pre, -dev) or GitHub flags it as a pre-release.
    // Patch releases such as 1.2.2 are stable and must reach the in-app updater.
    @JvmStatic
    fun isPreReleaseVersion(version: String?): Boolean {
        if (version.isNullOrBlank()) return false
        val v = version.trim().replace(Regex("^[vV_\\s-]+"), "")
        return Regex("(?i)(?:^|[-_.])(alpha|beta|rc|pre|dev)").containsMatchIn(v)
    }

    @JvmStatic
    fun isNewerVersion(latest: String?, current: String?): Boolean {
        if (latest == null || current == null) return false
        val cleanLatest = latest.trim().replace("(?i)^[vV_\\s-]+".toRegex(), "").replace("(?i)[^0-9.].*$".toRegex(), "")
        val cleanCurrent = current.trim().replace("(?i)^[vV_\\s-]+".toRegex(), "").replace("(?i)[^0-9.].*$".toRegex(), "")

        if (cleanLatest.isEmpty() || cleanCurrent.isEmpty()) return false

        val latestParts = cleanLatest.split(".")
        val currentParts = cleanCurrent.split(".")

        val length = Math.max(latestParts.size, currentParts.size)
        for (i in 0 until length) {
            var latestNum = 0
            var currentNum = 0
            if (i < latestParts.size) {
                try {
                    latestNum = latestParts[i].replace("[^0-9]".toRegex(), "").toInt()
                } catch (_: Exception) {}
            }
            if (i < currentParts.size) {
                try {
                    currentNum = currentParts[i].replace("[^0-9]".toRegex(), "").toInt()
                } catch (_: Exception) {}
            }
            if (latestNum > currentNum) return true
            if (latestNum < currentNum) return false
        }
        return false
    }
}
