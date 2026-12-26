/*
 * VelunaraWallpaperStudio.kt
 * Velunara Wallpaper Studio: the full-screen wallpaper module.
 *
 * - Real content: photos and art from Openverse (CC0 / Public Domain / CC BY / CC BY-SA) and
 *   animated backgrounds from Wikimedia Commons (CC0 / Public Domain), plus the local Velunara
 *   originals. Every remote item keeps its author, licence and source page.
 * - Two/three column gallery with large thumbnails, tabs (static, animated, favourites,
 *   downloads), category browser, search, progressive paging and offline/error states.
 * - Full-screen preview with resolution badge, attribution and apply / download / favourite.
 * - Local import of the user's own photos and videos, dim and frosted-glass controls.
 *
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.velunara.browser.R
import com.velunara.browser.compose.file.VelunaraFilePickerBridge
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.FilterChip
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.wallpaper.CommonsVideoProvider
import com.velunara.browser.wallpaper.OpenverseWallpaperProvider
import com.velunara.browser.wallpaper.VelunaraWallpaperManager
import com.velunara.browser.wallpaper.VelunaraVideoThumbs
import com.velunara.browser.wallpaper.WallpaperCategory
import com.velunara.browser.wallpaper.WallpaperCategories
import com.velunara.browser.wallpaper.WallpaperItem
import com.velunara.browser.wallpaper.WallpaperStudioStore
import com.velunara.browser.wallpaper.wallpaperResolutionLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

private enum class StudioTab { STATIC, ANIMATED, FAVORITES, DOWNLOADS }

private enum class StudioFailure { NONE, OFFLINE, ERROR }

private fun studioHasNetwork(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun brandTitle(context: Context, preset: WallpaperPreset): String =
    if (preset.titleRes != 0) context.getString(preset.titleRes) else preset.title

/**
 * The small, curated set of bundled originals.
 *
 * The previous implementation exposed every colour variant in the default gallery.  Those
 * files share the same orbital composition, so the first screen looked like duplicated cards.
 * Style-specific artwork remains available through the E-girl/Gothic/Anime provider categories;
 * the Originals tab now contains only the two genuinely distinct brand wallpapers.
 */
private fun velunaraOriginals(context: Context): List<WallpaperItem> =
    PRESET_WALLPAPERS
        .filter {
            it.id in setOf("velunara_violeta", "velunara_minimalista") &&
                !it.fullUrl.startsWith("velunara:animated:")
        }
        .map { preset ->
            WallpaperItem(
                id = preset.id,
                title = brandTitle(context, preset),
                category = "originals",
                thumbUrl = preset.fullUrl,
                fullUrl = preset.fullUrl,
                provider = "Velunara",
                license = "Velunara",
                author = "Velunara",
            )
        }

/** Animated backgrounds that ship with the app: procedural motion tiles and bundled videos. */
private fun bundledAnimated(context: Context): List<WallpaperItem> =
    PRESET_WALLPAPERS
        .filter { it.fullUrl.startsWith("velunara:animated:") || it.category == "Live Video" }
        .map { preset ->
            WallpaperItem(
                id = preset.id,
                title = brandTitle(context, preset),
                category = "animated",
                thumbUrl = preset.thumbUrl,
                fullUrl = preset.fullUrl,
                isVideo = true,
                provider = "Velunara Motion",
                license = "Velunara",
                author = "Velunara",
            )
        }

/** Curated still photos that ship as links, grouped into the Studio categories. */
private fun curatedFor(context: Context, categoryId: String): List<WallpaperItem> {
    val presets = when (categoryId) {
        "nature" -> listOf("Nature", "Mountains", "Ocean", "Flowers")
        "minimal", "amoled" -> listOf("Minimal & Dark")
        "space", "galaxies" -> listOf("Space & Neon")
        "abstract", "fantasy" -> listOf("Abstract")
        "cities", "japan", "architecture" -> listOf("City")
        "photography" -> listOf("Nature", "City", "Mountains", "Ocean")
        "gaming", "retro", "cyberpunk", "vaporwave" -> listOf("Technology", "Space & Neon")
        else -> emptyList()
    }
    return PRESET_WALLPAPERS.filter { it.category in presets }.map { preset ->
        WallpaperItem(
            id = preset.id,
            title = brandTitle(context, preset),
            category = categoryId,
            thumbUrl = preset.thumbUrl,
            fullUrl = preset.fullUrl,
            isVideo = preset.isVideo,
            provider = "Openverse",
            license = "Licencia del autor",
            author = "",
        )
    }
}

private fun localItemsFor(context: Context, category: WallpaperCategory): List<WallpaperItem> =
    if (category.localOnly) velunaraOriginals(context)
    else curatedFor(context, category.id)

/** Remove repeated provider entries before they reach the gallery. */
private fun uniqueWallpaperItems(items: List<WallpaperItem>): List<WallpaperItem> =
    items.distinctBy { item ->
        when {
            item.fullUrl.startsWith("android.resource://") -> item.fullUrl
            item.thumbUrl.isNotBlank() -> item.thumbUrl
            else -> "${item.title.trim().lowercase()}|${item.fullUrl}"
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraWallpaperStudio(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeUri = VelunaraWallpaperManager.wallpaperUri
    var currentDim by remember { mutableFloatStateOf(VelunaraWallpaperManager.wallpaperDim) }
    var currentBlur by remember { mutableFloatStateOf(VelunaraWallpaperManager.wallpaperBlur) }

    var tab by remember { mutableStateOf(StudioTab.STATIC) }
    var category by remember { mutableStateOf(WallpaperCategories.byId("originals")) }
    var query by remember { mutableStateOf("") }
    var appliedQuery by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }

    var items by remember { mutableStateOf<List<WallpaperItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(StudioFailure.NONE) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }

    var favoriteIds by remember { mutableStateOf(WallpaperStudioStore.favorites(context)) }
    var favoritesList by remember { mutableStateOf(WallpaperStudioStore.favoriteItems(context)) }
    var downloads by remember { mutableStateOf(WallpaperStudioStore.downloads(context)) }

    var preview by remember { mutableStateOf<WallpaperItem?>(null) }
    var tuningOpen by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableIntStateOf(0) }

    val loadingUri = VelunaraWallpaperManager.loadingUri
    LaunchedEffect(loadingUri) {
        val pending = loadingUri ?: return@LaunchedEffect
        delay(25_000L)
        VelunaraWallpaperManager.markReady(pending)
    }

    LaunchedEffect(tab, category.id, appliedQuery, reloadKey) {
        if (tab == StudioTab.FAVORITES || tab == StudioTab.DOWNLOADS) return@LaunchedEffect
        val local = if (tab == StudioTab.ANIMATED) bundledAnimated(context) else localItemsFor(context, category)
        items = local
        failure = StudioFailure.NONE
        notice = 0
        page = 1
        hasMore = false
        val term = appliedQuery.ifBlank { category.queries.firstOrNull().orEmpty() }
        if (term.isBlank()) return@LaunchedEffect
        loading = true
        try {
            val remote = if (tab == StudioTab.ANIMATED) {
                CommonsVideoProvider.search(term)
            } else {
                val queries = if (appliedQuery.isNotBlank()) listOf(appliedQuery) else category.queries.take(2)
                queries.flatMap { one -> OpenverseWallpaperProvider.search(one, 1, 16) }
            }
            val merged = uniqueWallpaperItems(local + remote)
            items = merged
            hasMore = tab == StudioTab.STATIC && remote.isNotEmpty()
            WallpaperStudioStore.remember(context, remote)
        } catch (_: Throwable) {
            failure = if (studioHasNetwork(context)) StudioFailure.ERROR else StudioFailure.OFFLINE
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore || tab != StudioTab.STATIC) return
        val term = appliedQuery.ifBlank { category.queries.firstOrNull().orEmpty() }
        if (term.isBlank()) return
        loadingMore = true
        val next = page + 1
        scope.launch {
            val more = runCatching { OpenverseWallpaperProvider.search(term, next, 20) }
                .getOrElse { emptyList() }
            if (more.isEmpty()) {
                hasMore = false
            } else {
                page = next
                items = uniqueWallpaperItems(items + more)
                WallpaperStudioStore.remember(context, more)
            }
            loadingMore = false
        }
    }

    fun toggleFavorite(item: WallpaperItem) {
        WallpaperStudioStore.toggleFavorite(context, item)
        favoriteIds = WallpaperStudioStore.favorites(context)
        favoritesList = WallpaperStudioStore.favoriteItems(context)
    }

    fun applyItem(item: WallpaperItem) {
        val full = item.localFile?.let { "file://$it" } ?: item.fullUrl
        val remote = full.startsWith("http", ignoreCase = true)
        val streamed = item.isVideo || full.contains(".m3u8", ignoreCase = true)
        when {
            !remote && !streamed -> VelunaraWallpaperManager.setWallpaper(context, full, currentDim, currentBlur)
            remote && !streamed -> {
                VelunaraWallpaperManager.markLoading(full)
                scope.launch {
                    val result = runCatching {
                        coil.Coil.imageLoader(context).execute(
                            ImageRequest.Builder(context)
                                .data(full)
                                .size(1080, 2400)
                                .build()
                        )
                    }.getOrNull()
                    if (result is coil.request.SuccessResult) {
                        VelunaraWallpaperManager.setWallpaper(context, full, currentDim, currentBlur)
                    } else {
                        VelunaraWallpaperManager.markReady(full)
                        Toast.makeText(context, R.string.wallpaper_download_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            else -> {
                if (remote) VelunaraWallpaperManager.markLoading(full)
                VelunaraWallpaperManager.setWallpaper(context, full, currentDim, currentBlur)
            }
        }
    }

    fun downloadItem(item: WallpaperItem) {
        if (downloadingId != null || !item.fullUrl.startsWith("https://")) return
        downloadingId = item.id
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val url = URL(item.fullUrl)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 12_000
                    connection.readTimeout = 45_000
                    connection.setRequestProperty("User-Agent", "VelunaraBrowser/1.2 (Android)")
                    try {
                        check(connection.responseCode == HttpURLConnection.HTTP_OK)
                        val length = connection.contentLengthLong
                        check(length < 0 || length <= 60_000_000L)
                        val path = url.path.lowercase()
                        val extension = when {
                            path.endsWith(".png") -> "png"
                            path.endsWith(".webm") -> "webm"
                            path.endsWith(".mp4") -> "mp4"
                            path.endsWith(".gif") -> "gif"
                            item.isVideo -> "mp4"
                            else -> "jpg"
                        }
                        val file = File(
                            WallpaperStudioStore.downloadDir(context),
                            item.id.replace(Regex("[^A-Za-z0-9_-]"), "_") + "." + extension
                        )
                        connection.inputStream.use { input ->
                            FileOutputStream(file).use { output -> input.copyTo(output) }
                        }
                        file
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
            if (saved != null) {
                WallpaperStudioStore.registerDownload(context, item, saved)
                downloads = WallpaperStudioStore.downloads(context)
                WallpaperStudioStore.remember(context, listOf(item))
                notice = R.string.wallpaper_studio_download_done
            } else {
                notice = R.string.wallpaper_download_failed
            }
            downloadingId = null
        }
    }

    fun findActivity(): ComponentActivity? {
        var current: Context = context
        while (current is ContextWrapper) {
            if (current is ComponentActivity) return current
            current = current.baseContext
        }
        return null
    }

    val handleSelectedFile: (File) -> Unit = handleFile@{ file ->
        val extension = file.extension.lowercase()
        val isVideoFile = extension in setOf("mp4", "webm", "mkv", "mov", "3gp", "avi", "ts", "flv", "m4v")
        if (isVideoFile) {
            scope.launch(Dispatchers.IO) {
                val local = runCatching {
                    val directory = File(context.filesDir, "wallpapers").apply { mkdirs() }
                    val target = File(directory, "live_wallpaper_${System.currentTimeMillis()}.$extension")
                    FileInputStream(file).use { input -> FileOutputStream(target).use { input.copyTo(it) } }
                    target
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    VelunaraWallpaperManager.setWallpaper(
                        context,
                        Uri.fromFile(local ?: file).toString(),
                        currentDim,
                        currentBlur
                    )
                    onDismissRequest()
                }
            }
        } else {
            pendingCropUri = Uri.fromFile(file)
        }
    }

    val systemFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.contains("video", ignoreCase = true)) {
            scope.launch(Dispatchers.IO) {
                val local = runCatching {
                    val directory = File(context.filesDir, "wallpapers").apply { mkdirs() }
                    val target = File(directory, "live_wallpaper_${System.currentTimeMillis()}.mp4")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { output -> input.copyTo(output) }
                    }
                    target
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    VelunaraWallpaperManager.setWallpaper(
                        context,
                        (local?.let { Uri.fromFile(it) } ?: uri).toString(),
                        currentDim,
                        currentBlur
                    )
                    onDismissRequest()
                }
            }
        } else {
            pendingCropUri = uri
        }
    }

    fun openDevicePicker() {
        val activity = findActivity()
        if (activity != null) {
            VelunaraFilePickerBridge.showFilePicker(
                activity = activity,
                mimeTypes = arrayOf("image/*", "video/*"),
                allowFolderSelection = false,
                allowMultiple = false,
                asModalDialog = true,
                onFileSelected = handleSelectedFile,
                onBrowseSystemFallback = { systemFallbackLauncher.launch("*/*") }
            )
        } else {
            systemFallbackLauncher.launch("*/*")
        }
    }

    val displayed = when (tab) {
        StudioTab.STATIC, StudioTab.ANIMATED -> items
        StudioTab.FAVORITES -> favoritesList
        StudioTab.DOWNLOADS -> downloads
    }.filter {
        query.isBlank() ||
            it.title.contains(query, ignoreCase = true) ||
            it.category.contains(query, ignoreCase = true)
    }

    VelunaraSheet(
        onDismissRequest = onDismissRequest,
        fullScreen = true,
        fillMaxContentHeight = true,
        modifier = Modifier.fillMaxHeight(0.96f),
    ) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = stringResource(R.string.wallpaper_studio_title),
                        style = VelunaraText.sheetTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.wallpaper_studio_subtitle),
                        style = VelunaraText.pageSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (activeUri != null) {
                    FilledTonalButton(
                        onClick = { VelunaraWallpaperManager.clearWallpaper(context) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ui_reset), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Search + tuning
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text(stringResource(R.string.wallpaper_studio_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                appliedQuery = ""
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_cancel))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    appliedQuery = query.trim()
                    reloadKey++
                }) {
                    Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.ui_search))
                }
                IconButton(onClick = { tuningOpen = !tuningOpen }) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.wallpaper_studio_adjust),
                        tint = if (tuningOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                items(StudioTab.entries.toList(), key = { it.name }) { option ->
                    FilterChip(
                        selected = tab == option,
                        onClick = {
                            tab = option
                            if (option == StudioTab.FAVORITES) favoritesList = WallpaperStudioStore.favoriteItems(context)
                            if (option == StudioTab.DOWNLOADS) downloads = WallpaperStudioStore.downloads(context)
                        },
                        label = { Text(stringResource(studioTabLabel(option)), style = VelunaraText.chip) },
                    )
                }
            }

            // Categories (only for the real-provider tabs)
            AnimatedVisibility(visible = tab == StudioTab.STATIC || tab == StudioTab.ANIMATED) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    items(WallpaperCategories.all, key = { it.id }) { option ->
                        FilterChip(
                            selected = category.id == option.id,
                            onClick = {
                                category = option
                                appliedQuery = ""
                                query = ""
                            },
                            label = { Text(stringResource(option.labelRes), style = VelunaraText.chip) },
                        )
                    }
                }
            }

            if (notice != 0) {
                Text(
                    text = stringResource(notice),
                    style = VelunaraText.caption,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }

            // Gallery
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading && displayed.isEmpty() -> StudioLoading()
                    displayed.isEmpty() -> StudioEmpty(
                        tab = tab,
                        failure = failure,
                        onRetry = { reloadKey++ },
                        onImport = { openDevicePicker() },
                    )
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (failure != StudioFailure.NONE) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                StudioFailureBanner(failure) { reloadKey++ }
                            }
                        }
                        items(displayed, key = { it.id }) { item ->
                            WallpaperCard(
                                item = item,
                                favorite = item.id in favoriteIds,
                                active = activeUri == item.fullUrl,
                                locked = loadingUri != null,
                                onClick = { preview = item },
                                onToggleFavorite = { toggleFavorite(item) },
                            )
                        }
                        if (hasMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                LaunchedEffect(displayed.size) { loadMore() }
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (loadingMore) {
                                        com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 28.dp)
                                    } else {
                                        TextButton(onClick = { loadMore() }) {
                                            Text(stringResource(R.string.wallpaper_studio_load_more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = tuningOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.ui_dimming_overlay, (currentDim * 100).toInt()),
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    VelunaraSlider(
                        value = currentDim,
                        onValueChange = {
                            currentDim = it
                            VelunaraWallpaperManager.updateDim(context, it)
                        },
                        valueRange = 0f..0.85f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(R.string.ui_frosted_glass_blur_dp, currentBlur.toInt()),
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    VelunaraSlider(
                        value = currentBlur,
                        onValueChange = {
                            currentBlur = it
                            VelunaraWallpaperManager.updateBlur(context, it)
                        },
                        valueRange = 0f..25f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Import own photo or video
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = { openDevicePicker() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_device_storage_crop_apply))
                }
            }
        }
    }

    preview?.let { item ->
        WallpaperPreviewDialog(
            item = item,
            favorite = item.id in favoriteIds,
            downloading = downloadingId == item.id,
            onDismiss = { preview = null },
            onToggleFavorite = { toggleFavorite(item) },
            onDownload = { downloadItem(item) },
            onApply = {
                applyItem(item)
                preview = null
            },
        )
    }

    pendingCropUri?.let { uriToCrop ->
        VelunaraWallpaperCropSheet(
            imageUri = uriToCrop,
            onDismiss = { pendingCropUri = null },
            onWallpaperCropped = { croppedLocalUri ->
                pendingCropUri = null
                VelunaraWallpaperManager.setWallpaper(context, croppedLocalUri.toString(), currentDim, currentBlur)
                onDismissRequest()
            },
        )
    }
}

private fun studioTabLabel(tab: StudioTab): Int = when (tab) {
    StudioTab.STATIC -> R.string.wallpaper_studio_tab_static
    StudioTab.ANIMATED -> R.string.wallpaper_studio_tab_animated
    StudioTab.FAVORITES -> R.string.wallpaper_studio_tab_favorites
    StudioTab.DOWNLOADS -> R.string.wallpaper_studio_tab_downloads
}

@Composable
private fun StudioLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 36.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.wallpaper_studio_loading),
                style = VelunaraText.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudioEmpty(
    tab: StudioTab,
    failure: StudioFailure,
    onRetry: () -> Unit,
    onImport: () -> Unit,
) {
    val message = when {
        failure == StudioFailure.OFFLINE -> R.string.wallpaper_studio_offline
        failure == StudioFailure.ERROR -> R.string.wallpaper_studio_error
        tab == StudioTab.FAVORITES -> R.string.wallpaper_studio_favorites_empty
        tab == StudioTab.DOWNLOADS -> R.string.wallpaper_studio_downloads_empty
        else -> R.string.wallpaper_studio_empty
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Icon(
                imageVector = when (tab) {
                    StudioTab.FAVORITES -> Icons.Rounded.FavoriteBorder
                    StudioTab.DOWNLOADS -> Icons.Rounded.CloudDownload
                    else -> Icons.Rounded.Wallpaper
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(message),
                style = VelunaraText.emptyState,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            if (failure != StudioFailure.NONE) {
                TextButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.wallpaper_studio_retry))
                }
            } else {
                TextButton(onClick = onImport) { Text(stringResource(R.string.ui_device_storage_crop_apply)) }
            }
        }
    }
}

@Composable
private fun StudioFailureBanner(failure: StudioFailure, onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (failure == StudioFailure.OFFLINE) R.string.wallpaper_studio_offline
                    else R.string.wallpaper_studio_error
                ),
                style = VelunaraText.caption,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.wallpaper_studio_retry)) }
        }
    }
}

@Composable
private fun WallpaperCard(
    item: WallpaperItem,
    favorite: Boolean,
    active: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(enabled = !locked, onClick = onClick),
        ) {
            StudioThumb(item)
            val badge = wallpaperResolutionLabel(item.width, item.height)
            if (badge.isNotBlank()) {
                StudioBadge(
                    text = badge,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                )
            }
            if (item.isVideo) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.ui_video),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (active) {
                StudioBadge(
                    text = stringResource(R.string.ui_selected),
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(32.dp),
            ) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.wallpaper_studio_favorite_toggle),
                        tint = if (favorite) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = VelunaraText.rowTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val meta = listOf(item.provider, item.author).filter { it.isNotBlank() }.joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = VelunaraText.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudioBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = Color.Black.copy(alpha = 0.55f),
    content: Color = Color.White,
) {
    Surface(shape = RoundedCornerShape(8.dp), color = container, modifier = modifier) {
        Text(
            text = text,
            style = VelunaraText.badge,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun StudioThumb(item: WallpaperItem) {
    val context = LocalContext.current
    if (item.fullUrl.startsWith("velunara:animated:")) {
        com.velunara.browser.wallpaper.VelunaraProceduralWallpaper(
            item.fullUrl,
            dim = 0f,
            blur = 0f,
            animate = false,
        )
        return
    }
    if (item.isVideo && item.thumbUrl.startsWith("https://thumb.wikimedia.org/")) {
        SubcomposeAsyncImage(
            model = item.thumbUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            loading = { StudioThumbLoading() },
            error = { StudioThumbFallback(true) },
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    if (item.isVideo) {
        val frame by produceState<File?>(
            initialValue = VelunaraVideoThumbs.cached(context, item.fullUrl),
            key1 = item.fullUrl,
        ) {
            value = VelunaraVideoThumbs.get(context, item.fullUrl)
        }
        val file = frame
        if (file == null) {
            StudioThumbLoading()
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(file).size(360, 540).crossfade(180).build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                loading = { StudioThumbLoading() },
                error = { StudioThumbFallback(true) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        return
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(if (item.localFile != null) File(item.localFile) else item.thumbUrl)
            .size(360, 540)
            .crossfade(180)
            .build(),
        contentDescription = item.title,
        contentScale = ContentScale.Crop,
        loading = { StudioThumbLoading() },
        error = { StudioThumbFallback(false) },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun StudioThumbLoading() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 26.dp)
    }
}

@Composable
private fun StudioThumbFallback(isVideo: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isVideo) Icons.Rounded.Movie else Icons.Rounded.BrokenImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun WallpaperPreviewDialog(
    item: WallpaperItem,
    favorite: Boolean,
    downloading: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onApply: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxSize().padding(10.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = VelunaraText.rowTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_close))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    StudioPreview(item)
                    val badge = wallpaperResolutionLabel(item.width, item.height)
                    if (badge.isNotBlank()) {
                        StudioBadge(
                            text = badge,
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    val details = listOfNotNull(
                        item.author.takeIf { it.isNotBlank() }?.let {
                            stringResource(R.string.wallpaper_studio_by, it)
                        },
                        item.license.takeIf { it.isNotBlank() }?.let {
                            stringResource(R.string.wallpaper_studio_license, it)
                        },
                        item.provider.takeIf { it.isNotBlank() }?.let {
                            stringResource(R.string.wallpaper_studio_source, it)
                        },
                    ).joinToString(" · ")
                    if (details.isNotBlank()) {
                        Text(
                            text = details,
                            style = VelunaraText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (item.sourceUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            Uri.parse(item.sourceUrl),
                                        )
                                    )
                                }
                            },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.wallpaper_studio_open_source), style = VelunaraText.caption)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.wallpaper_studio_favorite_toggle),
                                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(enabled = !downloading && item.fullUrl.startsWith("https://"), onClick = onDownload) {
                            if (downloading) {
                                com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 22.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.wallpaper_studio_download),
                                )
                            }
                        }
                        FilledTonalButton(onClick = onApply, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.wallpaper_studio_apply))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPreview(item: WallpaperItem) {
    val context = LocalContext.current
    if (item.fullUrl.startsWith("velunara:animated:")) {
        com.velunara.browser.wallpaper.VelunaraProceduralWallpaper(item.fullUrl, dim = 0f, blur = 0f, animate = true)
        return
    }
    if (item.isVideo) {
        val frame by produceState<File?>(
            initialValue = VelunaraVideoThumbs.cached(context, item.fullUrl),
            key1 = item.fullUrl,
        ) {
            value = VelunaraVideoThumbs.get(context, item.fullUrl)
        }
        val file = frame
        if (file != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(file).crossfade(180).build(),
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                loading = { StudioThumbLoading() },
                error = { StudioThumbFallback(true) },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            StudioThumbLoading()
        }
        return
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(if (item.localFile != null) File(item.localFile) else item.fullUrl)
            .size(1440, 2880)
            .crossfade(200)
            .build(),
        contentDescription = item.title,
        contentScale = ContentScale.Fit,
        loading = { StudioThumbLoading() },
        error = { StudioThumbFallback(false) },
        modifier = Modifier.fillMaxSize(),
    )
}
