package com.velunara.browser.torrent

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.preference.PreferenceManager
import com.velunara.browser.unit.Util1DM
import com.velunara.browser.view.VelunaraToast
import java.io.File

/**
 * Velunara Torrent Engine Manager
 *
 * Velunara has NO built-in BitTorrent client. It hands torrents to an app that has one:
 * 1. 1DM / 1DM+ (Official P2P SDK intent) for `.torrent` files and magnet links.
 * 2. "Hand-off" mode: `.torrent` files are downloaded as ordinary files, magnet links with a web
 *    seed (`ws=`) download that HTTP URL, and any other magnet link goes to the system chooser.
 *
 * Configured via Preference key "sp_torrent_engine" ("1DM", "EMBEDDED", "NATIVE").
 */
object VelunaraTorrentEngineManager {

    enum class TorrentEngineMode(val key: String, val title: String, val description: String) {
        ENGINE_1DM("1DM", "1DM Torrent Engine", "Integrates with 1DM/1DM+ for full BitTorrent P2P and DHT swarm downloads"),
        ENGINE_EMBEDDED("EMBEDDED", "Torrent hand-off", "Saves .torrent files and web seeds as normal downloads; magnet links open in another torrent app (Velunara has no built-in torrent client)")
    }

    @JvmStatic
    fun getSelectedEngineMode(context: Context): TorrentEngineMode {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        val modeStr = sp.getString("sp_torrent_engine", "1DM") ?: "1DM"
        return when (modeStr.uppercase()) {
            "EMBEDDED" -> TorrentEngineMode.ENGINE_EMBEDDED
            else -> TorrentEngineMode.ENGINE_1DM
        }
    }

    @JvmStatic
    fun isFirstTimeEnginePromptNeeded(context: Context): Boolean {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        return !sp.getBoolean("sp_download_engine_prompt_shown", false)
    }

    @JvmStatic
    fun setEnginePromptCompleted(context: Context) {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        sp.edit().putBoolean("sp_download_engine_prompt_shown", true).apply()
    }

    @JvmStatic
    fun setEngineMode(context: Context, mode: TorrentEngineMode) {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        sp.edit()
            .putString("sp_torrent_engine", mode.key)
            .putBoolean("sp_download_engine_prompt_shown", true)
            .apply()
    }

    @JvmStatic
    fun handleTorrentOrMagnet(
        activity: Activity,
        url: String,
        fileName: String? = null,
        mimeType: String? = null
    ): Boolean {
        val isMagnet = url.startsWith("magnet:", ignoreCase = true)
        val isTorrentFile = url.endsWith(".torrent", ignoreCase = true) || "application/x-bittorrent".equals(mimeType, ignoreCase = true)

        if (!isMagnet && !isTorrentFile) return false

        val selectedMode = getSelectedEngineMode(activity)
        if (selectedMode == TorrentEngineMode.ENGINE_1DM && Util1DM.is1DMInstalled(activity)) {
            return try {
                if (isMagnet) {
                    Util1DM.downloadMagnet(activity, url, true)
                } else {
                    Util1DM.downloadTorrent(activity, url, true)
                }
                VelunaraToast.show(activity, "Opening 1DM Torrent Downloader...")
                true
            } catch (e: Exception) {
                e.printStackTrace()
                launchNativeInAppTorrent(activity, url, fileName)
            }
        } else {
            return launchNativeInAppTorrent(activity, url, fileName)
        }
    }

    // Hand-off path: saves `.torrent` files and web seeds as normal downloads and passes magnet links to another app.
    private fun launchNativeInAppTorrent(activity: Activity, url: String, fileName: String?): Boolean {
        try {
            if (url.startsWith("magnet:", ignoreCase = true)) {
                val uri = Uri.parse(url)
                val topic = uri.getQueryParameter("dn") ?: fileName ?: "Torrent_Download"
                val webSeed = uri.getQueryParameter("ws")
                
                if (!webSeed.isNullOrBlank()) {
                    com.velunara.browser.download.VelunaraDownloadRouter.download(activity, webSeed, topic, null)
                    VelunaraToast.show(activity, "Downloading Torrent via WebSeed: $topic")
                } else {
                    // Open with system torrent handler intent as fallback
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    activity.startActivity(Intent.createChooser(intent, "Download Magnet Link"))
                }
            } else {
                val guessedName = fileName ?: "download.torrent"
                com.velunara.browser.download.VelunaraDownloadRouter.download(activity, url, guessedName, "application/x-bittorrent")
                VelunaraToast.show(activity, "Downloading Torrent File: $guessedName")
            }
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            VelunaraToast.show(activity, "Unable to handle Torrent link: ${e.message}")
            return false
        }
    }
}
