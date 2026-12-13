package com.velunara.browser.download

import android.content.Context

/**
 * DownloadSource
 * Authoritative classification for all download origins and plugins in Velunara.
 * Every download source coordinates with or delegates to the unified download subsystem.
 */
enum class DownloadSource(val identifier: String, val displayName: String) {
    // Primary browser core: Mozilla AbstractFetchDownloadService + GeckoViewFetchClient + VelunaraParallelFetchClient.
    HTTP_MOZILLA("mozilla", "Browser Core"),

    // Video / Social extraction plugin powered by yt-dlp + aria2c + ffmpeg.
    YTDLP("ytdlp", "Media / yt-dlp"),

    // Torrent / Magnet routing (1DM P2P, web seeds, or external torrent client).
    TORRENT("torrent", "Torrent / Magnet"),

    // External third-party download managers (1DM, ADM, Download Navi).
    EXTERNAL("external", "External Manager"),

    // The built-in self-updater (GitHub flavor). Bytes still move through the Mozilla pipeline; this tag only classifies the row.
    UPDATE("update", "App Update"),

    // blob:/data: payloads that exist only inside the page and are written out by Velunara itself.
    BLOB("blob", "Page Data"),

    // Reconstructed and remuxed streams (HLS / DASH TS-to-MP4) managed by VelunaraStreamDownloadEngine.
    STREAM("stream", "Stream / HLS");

    // True when Mozilla's download service owns the bytes and the notifications for this source.
    val isMozillaOwned: Boolean
        get() = this == HTTP_MOZILLA || this == UPDATE

    companion object {
        @JvmStatic
        fun fromIdentifier(id: String): DownloadSource {
            return values().firstOrNull { it.identifier.equals(id, ignoreCase = true) } ?: HTTP_MOZILLA
        }
    }
}

/**
 * VelunaraDownloadPlugin
 * Interface for secondary download sources plugging into Velunara's unified core.
 */
interface VelunaraDownloadPlugin {
    val source: DownloadSource
    fun canHandle(url: String, mimeType: String?): Boolean
    fun handle(
        context: Context,
        url: String,
        fileName: String? = null,
        mimeType: String? = null,
        headers: Map<String, String> = emptyMap()
    ): Boolean
}
