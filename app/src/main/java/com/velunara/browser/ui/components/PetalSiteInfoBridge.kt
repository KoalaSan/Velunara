package com.velunara.browser.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.ui.glass.LocalVelunaraGlassSource
import com.velunara.browser.browser.AlbumController

object VelunaraSiteInfoBridge {

    @JvmStatic
    fun showSiteInfoBottomSheet(
        activity: ComponentActivity,
        albumController: AlbumController?,
        onResetSiteData: Runnable
    ) {
        activity.runOnUiThread {
            try {
                val rootView = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
                if (rootView != null) {
                    com.velunara.browser.predictive.VelunaraContentSnapshot.capture(rootView)
                }
                var composeView: ComposeView? = null
                composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                    setContent {
                        DisposableEffect(Unit) {
                            onDispose {
                                com.velunara.browser.predictive.VelunaraContentSnapshot.clear()
                            }
                        }
                        val sp = PreferenceManager.getDefaultSharedPreferences(activity)
                        val fontState = com.velunara.browser.ui.theme.rememberFontState()
                        val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                        val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                        val isAmoled = sp.getBoolean("sp_amoled", false)

                        val colorStyle = try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }

                        val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                            ?: activity.findViewById(android.R.id.content)
                        CompositionLocalProvider(LocalVelunaraGlassSource provides hostSource) {
                            VelunaraExpressiveTheme(
                                dynamicColor = dynamicColor,
                                useAmoled = isAmoled,
                                fontState = fontState,
                                colorStyle = colorStyle,
                                paletteId = paletteId
                            ) {
                                var showSheet by remember { mutableStateOf(true) }
                                if (showSheet) {
                                    VelunaraSiteInfoBottomSheet(
                                        albumController = albumController,
                                        onDismissRequest = {
                                            showSheet = false
                                            val parentView = composeView?.parent as? android.view.ViewGroup
                                            parentView?.removeView(composeView)
                                        },
                                        onResetSiteData = {
                                            onResetSiteData.run()
                                            showSheet = false
                                            val parentView = composeView?.parent as? android.view.ViewGroup
                                            parentView?.removeView(composeView)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (rootView != null) {
                    rootView.addView(
                        composeView,
                        android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
