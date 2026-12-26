package com.velunara.browser.widget.glance

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Listens for system wallpaper changes and automatically refreshes all Velunara liquid glass widgets.
 *
 * Registered in AndroidManifest.xml for [WallpaperManager.ACTION_WALLPAPER_CHANGED].
 * When fired, clears the cached wallpaper bitmap and PNG tiles so the next widget update
 * re-slices the new wallpaper image.
 */
class VelunaraWallpaperChangedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_WALLPAPER_CHANGED) return
        try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.invalidateCaptures(context.applicationContext) } catch (_: Throwable) {}
        try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(context.applicationContext) } catch (_: Throwable) {}
    }
}
