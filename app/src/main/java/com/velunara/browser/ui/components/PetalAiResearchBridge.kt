package com.velunara.browser.ui.components

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import com.velunara.browser.activity.MainActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.compose.ai.ResearchMode
import com.velunara.browser.predictive.VelunaraContentSnapshot
import com.velunara.browser.ui.glass.LocalVelunaraGlassSource
import com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper
import com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme

object VelunaraAiResearchBridge {

    @JvmStatic
    fun showAiFeature(
        activity: ComponentActivity,
        pageTitle: String,
        pageUrl: String,
        pageContent: String
    ) {
        activity.runOnUiThread {
            showSummaryBoxDialog(
                activity = activity,
                pageTitle = pageTitle,
                pageUrl = pageUrl,
                pageContent = pageContent
            )
        }
    }

    private fun showActionSelectionDialog(
        activity: ComponentActivity,
        pageTitle: String,
        pageUrl: String,
        pageContent: String
    ) {
        try {
            val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                ?: activity.findViewById<android.view.View>(android.R.id.content)
                ?: activity.window.decorView
            VelunaraContentSnapshot.capture(hostSource)
            var composeView: ComposeView? = null
            composeView = ComposeView(activity).apply {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

                setContent {
                    val sp = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
                    val fontState = com.velunara.browser.ui.theme.rememberFontState()
                    val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                    val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                    val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                    val isAmoled = sp.getBoolean("sp_amoled", false)

                    val colorStyle = try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }

                    var isVisible by remember { mutableStateOf(true) }
                    val wallpaper = rememberVelunaraGlassWallpaper()

                    CompositionLocalProvider(
                        LocalVelunaraGlassSource provides hostSource,
                        LocalVelunaraGlassWallpaper provides wallpaper
                    ) {
                        VelunaraExpressiveTheme(
                            dynamicColor = dynamicColor,
                            useAmoled = isAmoled,
                            fontState = fontState,
                            colorStyle = colorStyle,
                            paletteId = paletteId
                        ) {
                            if (isVisible) {
                                VelunaraAiActionDialog(
                                    pageTitle = pageTitle,
                                    onSelectAction = { action, setAsDefault ->
                                        if (setAsDefault) {
                                            sp.edit().putString("sp_ai_default_action", action).apply()
                                        }
                                        isVisible = false
                                        VelunaraContentSnapshot.clear()
                                        (composeView?.parent as? ViewGroup)?.removeView(composeView)

                                        if (action == "SUMMARIZE") {
                                            showSummaryBoxDialog(
                                                activity = activity,
                                                pageTitle = pageTitle,
                                                pageUrl = pageUrl,
                                                pageContent = pageContent
                                            )
                                        } else if (action == "AI_SEARCH") {
                                            VelunaraAiSearchBridge.showAiSearchResult(activity, "")
                                        } else {
                                            showAiResearchSheet(
                                                activity = activity,
                                                pageTitle = pageTitle,
                                                pageUrl = pageUrl,
                                                pageContent = pageContent,
                                                initialMode = ResearchMode.CUSTOM,
                                                autoStart = false
                                            )
                                        }
                                    },
                                    onDismiss = {
                                        isVisible = false
                                        VelunaraContentSnapshot.clear()
                                        (composeView?.parent as? ViewGroup)?.removeView(composeView)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
            rootView?.addView(
                composeView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @JvmStatic
    @JvmOverloads
    fun showAiResearchSheet(
        activity: ComponentActivity,
        pageTitle: String,
        pageUrl: String,
        pageContent: String,
        initialMode: ResearchMode = ResearchMode.SUMMARY,
        autoStart: Boolean = true
    ) {
        activity.runOnUiThread {
            try {
                val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                    ?: activity.findViewById<android.view.View>(android.R.id.content)
                    ?: activity.window.decorView
                VelunaraContentSnapshot.capture(hostSource)
                var composeView: ComposeView? = null
                composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

                    setContent {
                        val sp = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
                        val fontState = com.velunara.browser.ui.theme.rememberFontState()
                        val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                        val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                        val isAmoled = sp.getBoolean("sp_amoled", false)

                        val colorStyle = try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }

                        var isVisible by remember { mutableStateOf(true) }
                        val wallpaper = rememberVelunaraGlassWallpaper()

                        CompositionLocalProvider(
                            LocalVelunaraGlassSource provides hostSource,
                            LocalVelunaraGlassWallpaper provides wallpaper
                        ) {
                            VelunaraExpressiveTheme(
                                dynamicColor = dynamicColor,
                                useAmoled = isAmoled,
                                fontState = fontState,
                                colorStyle = colorStyle,
                                paletteId = paletteId
                            ) {
                                if (isVisible) {
                                    VelunaraAiResearchSheet(
                                        pageTitle = pageTitle,
                                        pageUrl = pageUrl,
                                        pageContent = pageContent,
                                        initialMode = initialMode,
                                        autoStart = autoStart,
                                        onDismiss = {
                                            isVisible = false
                                            VelunaraContentSnapshot.clear()
                                            (composeView?.parent as? ViewGroup)?.removeView(composeView)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
                rootView?.addView(
                    composeView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @JvmStatic
    fun showSummaryBoxDialog(
        activity: ComponentActivity,
        pageTitle: String,
        pageUrl: String,
        pageContent: String
    ) {
        activity.runOnUiThread {
            try {
                val hostSource = activity.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                    ?: activity.findViewById<android.view.View>(android.R.id.content)
                    ?: activity.window.decorView
                VelunaraContentSnapshot.capture(hostSource)
                var composeView: ComposeView? = null
                composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

                    setContent {
                        val sp = remember { PreferenceManager.getDefaultSharedPreferences(activity) }
                        val fontState = com.velunara.browser.ui.theme.rememberFontState()
                        val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                        val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                        val isAmoled = sp.getBoolean("sp_amoled", false)

                        val colorStyle = try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }

                        var isVisible by remember { mutableStateOf(true) }
                        val wallpaper = rememberVelunaraGlassWallpaper()

                        CompositionLocalProvider(
                            LocalVelunaraGlassSource provides hostSource,
                            LocalVelunaraGlassWallpaper provides wallpaper
                        ) {
                            VelunaraExpressiveTheme(
                                dynamicColor = dynamicColor,
                                useAmoled = isAmoled,
                                fontState = fontState,
                                colorStyle = colorStyle,
                                paletteId = paletteId
                            ) {
                                if (isVisible) {
                                    VelunaraSummaryBoxDialog(
                                        pageTitle = pageTitle,
                                        pageUrl = pageUrl,
                                        pageContent = pageContent,
                                        onAskQuestion = {
                                            isVisible = false
                                            VelunaraContentSnapshot.clear()
                                            (composeView?.parent as? ViewGroup)?.removeView(composeView)
                                            showAiResearchSheet(
                                                activity = activity,
                                                pageTitle = pageTitle,
                                                pageUrl = pageUrl,
                                                pageContent = pageContent,
                                                initialMode = ResearchMode.CUSTOM,
                                                autoStart = false
                                            )
                                        },
                                        onOpenSettings = {
                                            isVisible = false
                                            VelunaraContentSnapshot.clear()
                                            (composeView?.parent as? ViewGroup)?.removeView(composeView)
                                            (activity as? MainActivity)?.openApiIntegrationsHub()
                                        },
                                        onDismiss = {
                                            isVisible = false
                                            VelunaraContentSnapshot.clear()
                                            (composeView?.parent as? ViewGroup)?.removeView(composeView)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                val rootView = activity.findViewById<ViewGroup>(android.R.id.content)
                rootView?.addView(
                    composeView,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
