/*
 * VelunaraAppLockBridge.kt
 * Java-interop bridge for launching App Lock Overlay and Configuration screens.
 */

package com.velunara.browser.compose.security

import android.app.Activity
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.predictive.VelunaraContentSnapshot
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme

object VelunaraAppLockBridge {

    @Volatile
    @JvmField
    var isLockOverlayShowing: Boolean = false

    @Volatile
    private var transientHandoffDeadlineMs: Long = 0L

    @JvmStatic
    fun isAppLockConfiguredAndEnabled(context: android.content.Context): Boolean {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        if (!sp.getBoolean("sp_app_lock_enabled", false)) return false
        val lockType = sp.getString("sp_app_lock_type", "FINGERPRINT") ?: "FINGERPRINT"
        val passcode = sp.getString("sp_app_lock_passcode", "") ?: ""
        val hasBiometric = lockType == "FINGERPRINT" &&
            com.velunara.browser.security.BiometricLockManager.canAuthenticate(context)
        return passcode.isNotBlank() || hasBiometric
    }

    @JvmStatic
    fun grantTransientHandoffUnlock(durationMs: Long = 5_000L) {
        transientHandoffDeadlineMs = android.os.SystemClock.elapsedRealtime() + durationMs
    }

    @JvmStatic
    fun consumeTransientHandoffUnlock(): Boolean {
        val deadline = transientHandoffDeadlineMs
        transientHandoffDeadlineMs = 0L
        return deadline > 0L && android.os.SystemClock.elapsedRealtime() <= deadline
    }

    @JvmStatic
    fun showLockOverlay(activity: Activity, onUnlocked: Runnable, onCancel: Runnable) {
        if (isLockOverlayShowing) return
        val decor = activity.window.decorView as? ViewGroup ?: return
        val browserActivity = activity as? MainActivity
        val rootView = activity.findViewById<android.view.View>(android.R.id.content) ?: activity.window.decorView
        VelunaraContentSnapshot.capture(rootView)
        isLockOverlayShowing = true
        try {
            activity.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } catch (_: Throwable) {}
        var composeView: ComposeView? = null
        composeView = ComposeView(activity).apply {
            if (activity is ComponentActivity) {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewTreeOnBackPressedDispatcherOwner(activity)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            }
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent {
                val snapshotBitmap = remember { VelunaraContentSnapshot.current?.asImageBitmap() }

                val context = LocalContext.current
                val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }
                var currentPaletteId by remember { mutableStateOf(sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId) }
                var isAmoled by remember { mutableStateOf(sp.getBoolean("sp_amoled", false)) }
                var isExpressiveColors by remember { mutableStateOf(sp.getBoolean("sp_expressive_colors", false)) }
                var useDynamic by remember { mutableStateOf(sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)) }
                var styleName by remember { mutableStateOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT") }

                DisposableEffect(sp) {
                    val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        when (key) {
                            "sp_palette_id" -> currentPaletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                            "sp_amoled" -> isAmoled = sp.getBoolean("sp_amoled", false)
                            "sp_expressive_colors" -> isExpressiveColors = sp.getBoolean("sp_expressive_colors", false)
                            "useDynamicColor" -> useDynamic = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                            "sp_color_style" -> styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        }
                    }
                    sp.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
                }

                val fontState = com.velunara.browser.ui.theme.rememberFontState()
                val colorStyle = remember(styleName) {
                    try { com.velunara.browser.ui.theme.ColorStyle.valueOf(styleName) } catch (e: Exception) { com.velunara.browser.ui.theme.ColorStyle.TONAL_SPOT }
                }

                VelunaraExpressiveTheme(
                    paletteId = currentPaletteId,
                    useAmoled = isAmoled,
                    dynamicColor = useDynamic,
                    expressiveColors = isExpressiveColors,
                    fontState = fontState,
                    colorStyle = colorStyle
                ) {
                    VelunaraAppLockScreen(
                        backgroundSnapshot = snapshotBitmap,
                        onUnlocked = {
                            val finishUnlock = {
                                isLockOverlayShowing = false
                                browserActivity?.isDecorOverlayShowing = false
                                try {
                                    val keepSecure = com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager
                                        .getIncognitoCount(activity) > 0
                                    if (!keepSecure) {
                                        activity.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                    }
                                } catch (_: Throwable) {}
                                onUnlocked.run()
                            }
                            composeView?.let { cv ->
                                cv.animate()
                                    .alpha(0f)
                                    .setDuration(180)
                                    .withEndAction {
                                        decor.removeView(cv)
                                        finishUnlock()
                                    }
                                    .start()
                            } ?: run {
                                finishUnlock()
                            }
                        },
                        onBackPress = {
                            onCancel.run()
                        }
                    )
                }
            }
            addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: android.view.View) {}
                override fun onViewDetachedFromWindow(v: android.view.View) {
                    removeOnAttachStateChangeListener(this)
                    isLockOverlayShowing = false
                    VelunaraContentSnapshot.clear()
                }
            })
        }
        browserActivity?.isDecorOverlayShowing = true
        decor.addView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    @JvmStatic
    fun showConfig(activity: Activity, onBack: Runnable) {
        val decor = activity.window.decorView as? ViewGroup ?: return
        val browserActivity = activity as? MainActivity
        val rootView = activity.findViewById<android.view.View>(android.R.id.content) ?: activity.window.decorView
        // Always snapshot what is on screen NOW (e.g. the Account page). A cached transition snapshot
        // from an earlier screen (the Settings hub) made predictive back preview the wrong page.
        VelunaraContentSnapshot.capturePreview(rootView)
        VelunaraContentSnapshot.capture(rootView, forceFresh = true)
        var composeView: ComposeView? = null
        composeView = ComposeView(activity).apply {
            if (activity is ComponentActivity) {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewTreeOnBackPressedDispatcherOwner(activity)
            }
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent {
                val snapshotBitmap = remember { VelunaraContentSnapshot.current?.asImageBitmap() }

                val context = LocalContext.current
                val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }
                var currentPaletteId by remember { mutableStateOf(sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId) }
                var isAmoled by remember { mutableStateOf(sp.getBoolean("sp_amoled", false)) }
                var isExpressiveColors by remember { mutableStateOf(sp.getBoolean("sp_expressive_colors", false)) }
                var useDynamic by remember { mutableStateOf(sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)) }
                var styleName by remember { mutableStateOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT") }

                DisposableEffect(sp) {
                    val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        when (key) {
                            "sp_palette_id" -> currentPaletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                            "sp_amoled" -> isAmoled = sp.getBoolean("sp_amoled", false)
                            "sp_expressive_colors" -> isExpressiveColors = sp.getBoolean("sp_expressive_colors", false)
                            "useDynamicColor" -> useDynamic = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                            "sp_color_style" -> styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                        }
                    }
                    sp.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
                }

                val fontState = com.velunara.browser.ui.theme.rememberFontState()
                val colorStyle = remember(styleName) {
                    try { com.velunara.browser.ui.theme.ColorStyle.valueOf(styleName) } catch (e: Exception) { com.velunara.browser.ui.theme.ColorStyle.TONAL_SPOT }
                }

                VelunaraExpressiveTheme(
                    paletteId = currentPaletteId,
                    useAmoled = isAmoled,
                    dynamicColor = useDynamic,
                    expressiveColors = isExpressiveColors,
                    fontState = fontState,
                    colorStyle = colorStyle
                ) {
                    VelunaraAppLockConfigScreen(
                        backgroundSnapshot = snapshotBitmap,
                        onBack = {
                            decor.removeView(composeView)
                            browserActivity?.isDecorOverlayShowing = false
                            onBack.run()
                        }
                    )
                }
            }
            addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: android.view.View) {}
                override fun onViewDetachedFromWindow(v: android.view.View) {
                    removeOnAttachStateChangeListener(this)
                    VelunaraContentSnapshot.clear()
                }
            })
        }
        browserActivity?.isDecorOverlayShowing = true
        decor.addView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }
}
