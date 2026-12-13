package com.velunara.browser.compose.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.wallpaper.VelunaraAnimatedWallpaperBackground
import com.velunara.browser.wallpaper.VelunaraWallpaperManager

/**
 * Draws the set wallpaper (or the glass background image, or the living Material background)
 * behind the page, full screen. Flat liquid-glass bars (non-floating bottom nav, bottom address
 * bar) point their glass at this view, so they show the wallpaper instead of the web page.
 *
 * The layer choice mirrors the home screen's layer 0 so both look the same.
 */
object VelunaraGlassBackdropBridge {
    @JvmStatic
    fun bind(composeView: ComposeView, activity: ComponentActivity) {
        if (composeView.tag == "VelunaraGlassBackdropBound") return
        composeView.tag = "VelunaraGlassBackdropBound"
        // The home screen normally loads these; do it here too so a web page never sees a blank backdrop.
        try {
            com.velunara.browser.profile.VelunaraProfileManager.init(activity)
            VelunaraWallpaperManager.init(activity)
        } catch (_: Throwable) {}
        composeView.apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                VelunaraExpressiveTheme {
                    val sp = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
                    val activeUri = VelunaraWallpaperManager.wallpaperUri
                    val isAmoled = remember { sp.getBoolean("sp_amoled", false) }
                    Box(Modifier.fillMaxSize()) {
                        if (!activeUri.isNullOrBlank()) {
                            VelunaraAnimatedWallpaperBackground(
                                wallpaperUri = activeUri,
                                dim = VelunaraWallpaperManager.wallpaperDim,
                                blur = VelunaraWallpaperManager.wallpaperBlur,
                                modifier = Modifier.fillMaxSize(),
                                renderVideo = false
                            )
                        } else {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (isAmoled) Color.Black else MaterialTheme.colorScheme.background
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
