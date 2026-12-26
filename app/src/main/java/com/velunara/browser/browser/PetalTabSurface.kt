package com.velunara.browser.browser

import android.graphics.Bitmap
import android.view.View

/**
 * VelunaraTabSurface
 * Authoritative single tab-surface interface backed by BrowserStore and VelunaraEngineBridge.
 * Unifies active rendered tab views (VelunaraTabViewController) and lightweight background
 * tab placeholders (PlaceholderTabController).
 */
interface VelunaraTabSurface {
    val tabView: View
    val albumView: View get() = tabView

    val title: String
    val url: String

    val tabId: String get() = ""

    val favicon: Bitmap? get() = null

    val isIncognito: Boolean get() = false

    val cachedPreviewBitmap: Bitmap? get() = null

    fun activate()
    fun deactivate()
    fun destroy() {}
}

// Extension bridge for legacy getter syntax across Kotlin callers without JVM signature clash
fun VelunaraTabSurface.getTabView(): View = tabView
fun VelunaraTabSurface.getAlbumView(): View = albumView
fun VelunaraTabSurface.getTitle(): String = title
fun VelunaraTabSurface.getUrl(): String = url
fun VelunaraTabSurface.getTabId(): String = tabId
fun VelunaraTabSurface.getFavicon(): Bitmap? = favicon
fun VelunaraTabSurface.isIncognito(): Boolean = isIncognito
fun VelunaraTabSurface.getCachedPreviewBitmap(): Bitmap? = cachedPreviewBitmap
