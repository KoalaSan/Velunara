/*
 * VelunaraWallpaperProviders.kt
 * Real, licensable wallpaper sources for Velunara Wallpaper Studio.
 *
 * Primary provider: Openverse (https://api.openverse.org). Free, no API key, no account and no
 * server of our own; it aggregates CC0 / Public Domain / CC BY / CC BY-SA photography and art.
 * Every result carries its author, licence and source page, which the Studio shows in the preview.
 * Secondary provider: Wikimedia Commons videos (CC0 / public domain), already used for animated
 * backgrounds. A wallpaper that cannot be licensed for reuse is never returned.
 *
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.wallpaper

import com.velunara.browser.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** One wallpaper shown in the Studio, from a local resource or a verified remote provider. */
data class WallpaperItem(
    val id: String,
    val title: String,
    val category: String,
    val thumbUrl: String,
    val fullUrl: String,
    val isVideo: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val author: String = "",
    val license: String = "",
    val licenseUrl: String = "",
    val sourceUrl: String = "",
    val provider: String = "",
    val localFile: String? = null,
)

/** A Studio category: a display name plus the queries used against the real providers. */
data class WallpaperCategory(
    val id: String,
    @androidx.annotation.StringRes val labelRes: Int,
    val queries: List<String>,
    val localOnly: Boolean = false,
)

object WallpaperCategories {
    val all = listOf(
        WallpaperCategory("originals", R.string.wallpaper_cat_originals, emptyList(), localOnly = true),
        WallpaperCategory("egirl", R.string.wallpaper_cat_egirl, listOf("pastel goth portrait neon", "egirl aesthetic pink")),
        WallpaperCategory("gothic", R.string.wallpaper_cat_gothic, listOf("gothic cathedral dark", "gothic architecture night")),
        WallpaperCategory("anime", R.string.wallpaper_cat_anime, listOf("anime illustration", "anime landscape art")),
        WallpaperCategory("manga", R.string.wallpaper_cat_manga, listOf("manga drawing", "japanese comic art")),
        WallpaperCategory("kawaii", R.string.wallpaper_cat_kawaii, listOf("kawaii pastel", "cute plush pastel")),
        WallpaperCategory("y2k", R.string.wallpaper_cat_y2k, listOf("y2k aesthetic", "2000s chrome pink")),
        WallpaperCategory("cyberpunk", R.string.wallpaper_cat_cyberpunk, listOf("cyberpunk neon city", "neon street night")),
        WallpaperCategory("vaporwave", R.string.wallpaper_cat_vaporwave, listOf("vaporwave", "retro synthwave neon")),
        WallpaperCategory("amoled", R.string.wallpaper_cat_amoled, listOf("black abstract minimal", "dark texture black")),
        WallpaperCategory("minimal", R.string.wallpaper_cat_minimal, listOf("minimalist architecture", "minimal pattern")),
        WallpaperCategory("nature", R.string.wallpaper_cat_nature, listOf("forest landscape", "mountain lake")),
        WallpaperCategory("space", R.string.wallpaper_cat_space, listOf("nebula space", "milky way night sky")),
        WallpaperCategory("galaxies", R.string.wallpaper_cat_galaxies, listOf("galaxy stars", "astrophotography deep sky")),
        WallpaperCategory("photography", R.string.wallpaper_cat_photography, listOf("street photography", "fine art photography")),
        WallpaperCategory("architecture", R.string.wallpaper_cat_architecture, listOf("modern architecture facade", "brutalist building")),
        WallpaperCategory("cities", R.string.wallpaper_cat_cities, listOf("city skyline night", "urban lights long exposure")),
        WallpaperCategory("japan", R.string.wallpaper_cat_japan, listOf("japan street night", "kyoto temple")),
        WallpaperCategory("abstract", R.string.wallpaper_cat_abstract, listOf("abstract gradient art", "fluid paint abstract")),
        WallpaperCategory("fantasy", R.string.wallpaper_cat_fantasy, listOf("fantasy landscape art", "magic forest illustration")),
        WallpaperCategory("retro", R.string.wallpaper_cat_retro, listOf("retro 80s neon", "vintage poster texture")),
        WallpaperCategory("gaming", R.string.wallpaper_cat_gaming, listOf("arcade neon", "video game art")),
    )

    fun byId(id: String): WallpaperCategory = all.firstOrNull { it.id == id } ?: all.first()
}

/** HD / FHD / 2K / 4K badge based on the original resolution, empty when unknown. */
fun wallpaperResolutionLabel(width: Int, height: Int): String {
    val longest = maxOf(width, height)
    return when {
        longest >= 3840 -> "4K"
        longest >= 2560 -> "2K"
        longest >= 1920 -> "FHD"
        longest >= 1200 -> "HD"
        else -> ""
    }
}

object OpenverseWallpaperProvider {
    private const val ENDPOINT = "https://api.openverse.org/v1/images/"
    private const val USER_AGENT = "VelunaraBrowser/1.2 (Android wallpaper studio; +https://velunara.example)"
    private val ALLOWED_LICENSES = setOf("cc0", "pdm", "by", "by-sa")

    /** Real search against Openverse. Throws on network or HTTP errors so the UI can show a state. */
    suspend fun search(query: String, page: Int = 1, pageSize: Int = 24): List<WallpaperItem> =
        withContext(Dispatchers.IO) {
            val q = query.trim().take(80).ifBlank { "landscape" }
            val params = listOf(
                "q" to q,
                "page" to page.toString(),
                "page_size" to pageSize.toString(),
                "license" to "cc0,pdm,by,by-sa",
                "extension" to "jpg,jpeg,png",
                "mature" to "false",
                "filter_dead" to "true",
            ).joinToString("&") { (key, value) ->
                "$key=${URLEncoder.encode(value, "UTF-8")}"
            }
            val connection = URL("$ENDPOINT?$params").openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            try {
                check(connection.responseCode == HttpURLConnection.HTTP_OK)
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parse(body, q)
            } finally {
                connection.disconnect()
            }
        }

    internal fun parse(json: String, category: String): List<WallpaperItem> {
        val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
        val items = (0 until results.length()).mapNotNull { index ->
            val obj = results.optJSONObject(index) ?: return@mapNotNull null
            val license = obj.optString("license").lowercase()
            if (license !in ALLOWED_LICENSES) return@mapNotNull null
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val full = obj.optString("url")
            val thumb = obj.optString("thumbnail")
            if (!full.startsWith("https://") || !thumb.startsWith("https://")) return@mapNotNull null
            WallpaperItem(
                id = "openverse_$id",
                title = obj.optString("title").ifBlank { "Openverse" }.take(90),
                category = category,
                thumbUrl = thumb,
                fullUrl = full,
                width = obj.optInt("width", 0),
                height = obj.optInt("height", 0),
                author = obj.optString("creator").ifBlank { obj.optString("source") }.take(70),
                license = license.uppercase(),
                licenseUrl = obj.optString("license_url"),
                sourceUrl = obj.optString("foreign_landing_url"),
                provider = "Openverse",
            )
        }
        // Prefer originals that hold up full screen; small ones are still better than an empty grid.
        val wide = items.filter { it.width == 0 || it.width >= 800 }
        return if (wide.size >= 4) wide else items
    }
}

/** Wikimedia Commons videos (CC0 / public domain) surfaced as animated wallpapers. */
object CommonsVideoProvider {
    suspend fun search(term: String): List<WallpaperItem> =
        CommonsWallpaperCatalog.search(term).map { video ->
            WallpaperItem(
                id = "commons_${video.id}",
                title = video.title,
                category = "animated",
                thumbUrl = video.thumbnailUrl,
                fullUrl = video.videoUrl,
                isVideo = true,
                license = "CC0",
                licenseUrl = "https://commons.wikimedia.org/wiki/Commons:Licensing",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:${URLEncoder.encode(video.title.replace(' ', '_'), "UTF-8")}",
                provider = "Wikimedia Commons",
            )
        }
}
