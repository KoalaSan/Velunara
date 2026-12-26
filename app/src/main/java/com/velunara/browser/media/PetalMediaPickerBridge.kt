package com.velunara.browser.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.ui.theme.defaultPaletteId
import com.velunara.browser.ui.theme.isDynamicColorSupported
import androidx.compose.material3.ModalBottomSheet

object VelunaraMediaPickerBridge {

    private var activeDismissAction: (() -> Unit)? = null

    @JvmStatic
    fun showMediaPicker(
        activity: ComponentActivity,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: WebChromeClient.FileChooserParams?,
        onBrowseSystemFallback: () -> Unit
    ) {
        activity.runOnUiThread {
            try {
                activeDismissAction?.invoke()
            } catch (_: Exception) {}
            activeDismissAction = null

            var isHandled = false

            val allowMultiple = fileChooserParams != null && fileChooserParams.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
            val acceptTypes = fileChooserParams?.acceptTypes

            val isExplicitNonMedia = acceptTypes != null && acceptTypes.isNotEmpty() && acceptTypes.none {
                val lower = it.lowercase()
                lower.contains("image") || lower.contains("video") || lower.contains("audio") || lower.contains("*/*") || lower.isEmpty()
            }
            if (isExplicitNonMedia) {
                onBrowseSystemFallback()
                return@runOnUiThread
            }

            val decorView = activity.window?.decorView as? android.view.ViewGroup ?: return@runOnUiThread
            lateinit var composeView: ComposeView

            val dismissAction: () -> Unit = {
                if (activeDismissAction != null) {
                    activeDismissAction = null
                    if (composeView.parent != null) {
                        decorView.removeView(composeView)
                    }
                    composeView.clearFocus()
                    if (!isHandled) {
                        filePathCallback?.onReceiveValue(null)
                    }
                }
            }
            activeDismissAction = dismissAction

            val composeViewInstance = ComposeView(activity).apply {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)

                setContent {
                    val sp = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
                    val fontState = com.velunara.browser.ui.theme.rememberFontState()
                    var styleName by remember { mutableStateOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT") }
                    var paletteId by remember { mutableStateOf(sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId) }
                    var dynamicColor by remember { mutableStateOf(sp.getBoolean("useDynamicColor", isDynamicColorSupported)) }
                    var isAmoled by remember { mutableStateOf(sp.getBoolean("sp_amoled", false)) }

                    DisposableEffect(sp) {
                        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                            when (key) {
                                "sp_color_style" -> styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                                "sp_palette_id" -> paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
                                "useDynamicColor" -> dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)
                                "sp_amoled" -> isAmoled = sp.getBoolean("sp_amoled", false)
                            }
                        }
                        sp.registerOnSharedPreferenceChangeListener(listener)
                        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
                    }

                    val colorStyle = remember(styleName) {
                        try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }
                    }

                    VelunaraExpressiveTheme(
                        darkTheme = isSystemInDarkTheme(),
                        dynamicColor = dynamicColor,
                        useAmoled = isAmoled,
                        fontState = fontState,
                        colorStyle = colorStyle,
                        paletteId = paletteId
                    ) {
                        val isGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
                        val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                            ?: activity.findViewById(android.R.id.content)

                        androidx.compose.runtime.CompositionLocalProvider(
                            com.velunara.browser.ui.glass.LocalVelunaraGlassSource provides hostSource
                        ) {
                            com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = dismissAction,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isGlass) null else MaterialTheme.colorScheme.surfaceContainerHigh,
        blurSurface = com.velunara.browser.ui.blur.VelunaraBlurSurface.MEDIA,
    ) {

                                    VelunaraMediaPickerBottomSheet(
                                        allowMultiple = allowMultiple,
                                        acceptTypes = acceptTypes,
                                        onMediaSelected = { uris ->
                                            isHandled = true
                                            filePathCallback?.onReceiveValue(uris.toTypedArray())
                                            dismissAction()
                                        },
                                        onDismissRequest = dismissAction,
                                        onBrowseSystemFiles = {
                                            isHandled = true
                                            dismissAction()
                                            onBrowseSystemFallback()
                                        }
                                    )
                                
    }
                        }
                    }
                }
            }
            composeView = composeViewInstance

            decorView.addView(
                composeView,
                android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
    }
}
