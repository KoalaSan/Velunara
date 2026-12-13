/*
 * WallpaperStudioStore.kt
 * Local-only persistence for Velunara Wallpaper Studio: favourites, downloaded files and the
 * metadata (author, licence, source) needed to show them again offline.
 * No account, no cookie, nothing leaves the device.
 *
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.wallpaper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object WallpaperStudioStore {
    private const val PREFS = "velunara_wallpaper_studio"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_KNOWN = "known_items"
    private const val KEY_DOWNLOADS = "downloads"
    private const val MAX_KNOWN = 400

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun downloadDir(context: Context): File =
        File(context.applicationContext.filesDir, "wallpaper_downloads").apply { mkdirs() }

    fun favorites(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_FAVORITES, emptySet()).orEmpty()

    /** Adds or removes a favourite and remembers its metadata so it renders after a restart. */
    fun toggleFavorite(context: Context, item: WallpaperItem): Boolean {
        val current = favorites(context).toMutableSet()
        val added = if (!current.add(item.id)) {
            current.remove(item.id)
            false
        } else true
        prefs(context).edit().putStringSet(KEY_FAVORITES, current).apply()
        if (added) remember(context, listOf(item))
        return added
    }

    fun remember(context: Context, items: List<WallpaperItem>) {
        if (items.isEmpty()) return
        val known = known(context).toMutableMap()
        items.forEach { known[it.id] = it }
        if (known.size > MAX_KNOWN) {
            val excess = known.keys.drop(MAX_KNOWN)
            excess.forEach { known.remove(it) }
        }
        val array = JSONArray()
        known.values.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY_KNOWN, array.toString()).apply()
    }

    fun known(context: Context): Map<String, WallpaperItem> {
        val raw = prefs(context).getString(KEY_KNOWN, null) ?: return emptyMap()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyMap()
        val map = LinkedHashMap<String, WallpaperItem>()
        for (index in 0 until array.length()) {
            val obj = array.optJSONObject(index) ?: continue
            val item = obj.toItem() ?: continue
            map[item.id] = item
        }
        return map
    }

    fun favoriteItems(context: Context): List<WallpaperItem> {
        val known = known(context)
        return favorites(context).mapNotNull { known[it] }
    }

    fun downloads(context: Context): List<WallpaperItem> {
        val raw = prefs(context).getString(KEY_DOWNLOADS, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.toItem() }
            .filter { item -> item.localFile?.let { File(it).exists() } == true }
    }

    fun registerDownload(context: Context, item: WallpaperItem, file: File) {
        val stored = item.copy(localFile = file.absolutePath)
        val list = downloads(context).filterNot { it.id == stored.id } + stored
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY_DOWNLOADS, array.toString()).apply()
        remember(context, listOf(item))
    }

    fun removeDownload(context: Context, id: String) {
        downloads(context).firstOrNull { it.id == id }?.localFile?.let { runCatching { File(it).delete() } }
        val list = downloads(context).filterNot { it.id == id }
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        prefs(context).edit().putString(KEY_DOWNLOADS, array.toString()).apply()
    }

    private fun WallpaperItem.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("category", category)
        put("thumb", thumbUrl)
        put("full", fullUrl)
        put("video", isVideo)
        put("w", width)
        put("h", height)
        put("author", author)
        put("license", license)
        put("licenseUrl", licenseUrl)
        put("sourceUrl", sourceUrl)
        put("provider", provider)
        localFile?.let { put("local", it) }
    }

    private fun JSONObject.toItem(): WallpaperItem? {
        val id = optString("id").takeIf { it.isNotBlank() } ?: return null
        return WallpaperItem(
            id = id,
            title = optString("title"),
            category = optString("category"),
            thumbUrl = optString("thumb"),
            fullUrl = optString("full"),
            isVideo = optBoolean("video", false),
            width = optInt("w", 0),
            height = optInt("h", 0),
            author = optString("author"),
            license = optString("license"),
            licenseUrl = optString("licenseUrl"),
            sourceUrl = optString("sourceUrl"),
            provider = optString("provider"),
            localFile = optString("local").takeIf { it.isNotBlank() },
        )
    }
}
