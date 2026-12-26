package com.velunara.browser.wallpaper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Public-domain and CC0 videos from Wikimedia Commons. No API key or bundled media. */
internal object CommonsWallpaperCatalog {
    data class Video(val id: String, val title: String, val videoUrl: String, val thumbnailUrl: String)

    suspend fun search(term: String): List<Video> = withContext(Dispatchers.IO) {
        val query = term.trim().take(80).ifBlank { "rain" }
        val params = mapOf(
            "action" to "query", "generator" to "search", "gsrsearch" to "$query filetype:video",
            "gsrnamespace" to "6", "gsrlimit" to "35", "prop" to "imageinfo",
            "iiprop" to "url|mime|size|extmetadata", "iiurlwidth" to "320", "format" to "json"
        ).entries.joinToString("&") { (key, value) ->
            "$key=${URLEncoder.encode(value, "UTF-8")}" 
        }
        val connection = URL("https://commons.wikimedia.org/w/api.php?$params")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.setRequestProperty("User-Agent", "VelunaraBrowser/1.0 (Android wallpaper catalog)")
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK)
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parse(json: String): List<Video> {
        val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        return pages.keys().asSequence().mapNotNull { key ->
            val page = pages.optJSONObject(key) ?: return@mapNotNull null
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@mapNotNull null
            val license = info.optJSONObject("extmetadata")?.optJSONObject("LicenseShortName")
                ?.optString("value") ?: return@mapNotNull null
            if (license != "CC0" && license != "Public domain") return@mapNotNull null
            if (info.optString("mime") !in setOf("video/webm", "video/mp4")) return@mapNotNull null
            if (info.optLong("size", Long.MAX_VALUE) !in 1..40_000_000L) return@mapNotNull null
            val url = info.optString("url")
            val thumb = info.optString("thumburl")
            if (!url.startsWith("https://upload.wikimedia.org/") ||
                !thumb.startsWith("https://thumb.wikimedia.org/")) return@mapNotNull null
            val title = page.optString("title").removePrefix("File:").substringBeforeLast('.')
            Video(key, title, url, thumb)
        }.take(12).toList()
    }
}
