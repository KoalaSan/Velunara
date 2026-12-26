package com.velunara.browser.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import com.velunara.browser.ui.theme.layout.cornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Whether the Monitor-style blur effect (scrim blur behind sheets)
 * is enabled. Ported from RV System Monitor's `LocalBlurEffectEnabled`. Backed by the
 * "sp_blur_effect_enabled" preference, defaulting to on.
 */
val LocalVelunaraBlurEffectEnabled = compositionLocalOf { true }

@RequiresOptIn(message = "This API is experimental and subject to change.")
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER)
annotation class ExperimentalMaterial3ExpressiveApi

val isDynamicColorSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

val defaultPaletteId: String
    get() = if (SeasonalEvent.isHalloweenActive) "halloween" else "velunara"

enum class ThemeConfig {
    FOLLOW_SYSTEM, LIGHT, DARK
}

// Pure-black window with a near-black elevation ladder for AMOLED panels.
fun ColorScheme.applyAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF222222),
    surfaceVariant = Color(0xFF1C1C1C)
)

// Reads the live theme prefs; subscribes the caller to [VelunaraThemePrefs] so changes apply instantly.
@Composable
private fun themePrefs(): android.content.SharedPreferences {
    @Suppress("UNUSED_VARIABLE") val revision = VelunaraThemePrefs.revision
    return androidx.preference.PreferenceManager.getDefaultSharedPreferences(LocalContext.current)
}

/**
 * Velunara Material 3 Theme with Android 12+ Dynamic Color, Stride Palettes, Custom Fonts (Width, Weight, Roundness), Color Styles & AMOLED Black support.
 * For Android 12+ devices, defaults to system Material You colors; for devices below Android 12, defaults to the Velunara palette.
 */
@Composable
fun VelunaraExpressiveTheme(
    darkTheme: Boolean = run {
        val sp = themePrefs()
        val configStr = sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM"
        val config = try { ThemeConfig.valueOf(configStr) } catch (e: Exception) { ThemeConfig.FOLLOW_SYSTEM }
        when (config) {
            ThemeConfig.FOLLOW_SYSTEM -> isSystemInDarkTheme()
            ThemeConfig.LIGHT -> false
            ThemeConfig.DARK -> true
        }
    },
    dynamicColor: Boolean = run {
        val sp = themePrefs()
        if (SeasonalEvent.isHalloweenActive && !sp.contains("useDynamicColor")) {
            false
        } else {
            sp.getBoolean("useDynamicColor", isDynamicColorSupported)
        }
    },
    useAmoled: Boolean = run {
        val sp = themePrefs()
        sp.getBoolean("sp_amoled", false)
    },
    expressiveColors: Boolean = run {
        val sp = themePrefs()
        sp.getBoolean("sp_expressive_colors", true)
    },
    fontState: FontState = rememberFontState(),
    colorStyle: ColorStyle = run {
        val sp = themePrefs()
        val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
        try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }
    },
    paletteId: String = run {
        val sp = themePrefs()
        val stored = sp.getString("sp_palette_id", null)
        if (stored == null) {
            defaultPaletteId
        } else if (SeasonalEvent.isHalloweenActive && stored == "velunara" && !sp.getBoolean("sp_palette_manually_selected", false)) {
            "halloween"
        } else {
            stored
        }
    },
    blurEffectEnabled: Boolean = run {
        val sp = themePrefs()
        sp.getBoolean("sp_blur_effect_enabled", true)
    },
    expressiveShapesEnabled: Boolean = run {
        val sp = themePrefs()
        sp.getBoolean(VelunaraMaterialShapes.PREF_EXPRESSIVE_SHAPES_ENABLED, true)
    },
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val sp = remember { androidx.preference.PreferenceManager.getDefaultSharedPreferences(context) }
    var glassRevision by remember(sp) { androidx.compose.runtime.mutableIntStateOf(0) }
    var themeRevision by remember(sp) { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(sp) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("sp_liquid_glass_") || key == "sp_stride_glass_nav" || key == "sp_ui_experience") {
                glassRevision++
            } else if (key == "sp_expressive_colors" || key == "sp_color_style" || key == "sp_palette_id" || key == "sp_amoled" || key == "useDynamicColor" || key == "sp_theme_config") {
                themeRevision++
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val effectiveExpressiveColors = if (themeRevision >= 0) sp.getBoolean("sp_expressive_colors", expressiveColors) else expressiveColors
    val effectiveUseAmoled = if (themeRevision >= 0) sp.getBoolean("sp_amoled", useAmoled) else useAmoled

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        paletteId == CUSTOM_PALETTE_ID -> {
            // Seed-based palette: the style is part of the generation, so it is not applied again below.
            VelunaraCustomPalette.scheme(VelunaraCustomPalette.spec(context), colorStyle, darkTheme)
        }
        else -> {
            val palette = paletteById(paletteId)
            if (darkTheme) palette.dark else palette.light
        }
    }

    val isCustomGenerated = !(dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) && paletteId == CUSTOM_PALETTE_ID
    var colorScheme = if (isCustomGenerated) baseScheme else baseScheme
        .applyStyle(colorStyle)

    // Palette mixing: secondary / tertiary can come from other palettes at the same time.
    val mixConfig = VelunaraPaletteMix.config(context)
    if (mixConfig.active) {
        colorScheme = VelunaraPaletteMix.apply(
            colorScheme, mixConfig, VelunaraCustomPalette.spec(context), darkTheme, colorStyle, context
        )
    }

    if (effectiveExpressiveColors) {
        colorScheme = if (darkTheme) {
            if (effectiveUseAmoled) {
                // When AMOLED is active with expressive colors, surface containers use high contrast dark ladder
                colorScheme.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0B0B0B),
                    surfaceContainer = Color(0xFF141414),
                    surfaceContainerHigh = Color(0xFF1E1E1E),
                    surfaceContainerHighest = Color(0xFF282828),
                    surfaceVariant = Color(0xFF1C1C1C)
                )
            } else colorScheme
        } else colorScheme
    }

    if (darkTheme && effectiveUseAmoled && !effectiveExpressiveColors) {
        colorScheme = colorScheme.applyAmoled()
    }

    // Legacy View system (dialogs, popups, snackbars, XML) follows the exact same scheme.
    val bridgeContext = LocalContext.current
    SideEffect { VelunaraViewThemeBridge.publish(bridgeContext, colorScheme) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            WindowCompat.setDecorFitsSystemWindows(activity.window, false)
            activity.window.statusBarColor = android.graphics.Color.TRANSPARENT
            activity.window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val glassEnabled = com.velunara.browser.ui.containment.isLiquidGlassEnabled()
    val wallpaper = if (glassEnabled) com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper() else null
    val hapticFeedback = androidx.compose.runtime.remember(context) { VelunaraHapticFeedback(context) }
    var hapticsEnabled by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(sp.getBoolean("sp_touch_haptics", true))
    }

    var expressiveShapesState by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(expressiveShapesEnabled)
    }
    var expressiveHeaderState by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(
            sp.getBoolean(com.velunara.browser.ui.components.VelunaraHeaderState.PREF_EXPRESSIVE_HEADER_ENABLED, true)
        )
    }

    // Single live source of truth for switch/slider/shape/corner/fling/motion settings.
    com.velunara.browser.ui.theme.layout.VelunaraLayoutState.install(androidx.compose.ui.platform.LocalContext.current)
    val layoutSettingsState = com.velunara.browser.ui.theme.layout.VelunaraLayoutState.settings

    // Expressive button shape system: seed the live state, then follow preference changes.
    androidx.compose.runtime.remember(sp) {
        VelunaraShapeState.preset = ExpressiveButtonPreset.fromId(sp.getString(VelunaraShapePrefs.KEY_BUTTON_PRESET, null))
        VelunaraShapeState.amount = ExpressiveShapeAmount.fromId(sp.getString(VelunaraShapePrefs.KEY_SHAPE_AMOUNT, null))
        VelunaraShapeState.enabled = expressiveShapesEnabled
        true
    }
    androidx.compose.runtime.SideEffect {
        VelunaraShapeState.enabled = expressiveShapesState
        com.velunara.browser.ui.components.VelunaraHeaderState.enabled = expressiveHeaderState
    }

    androidx.compose.runtime.DisposableEffect(sp) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == VelunaraShapePrefs.KEY_BUTTON_PRESET) {
                VelunaraShapeState.preset = ExpressiveButtonPreset.fromId(sp.getString(key, null))
            } else if (key == VelunaraShapePrefs.KEY_SHAPE_AMOUNT) {
                VelunaraShapeState.amount = ExpressiveShapeAmount.fromId(sp.getString(key, null))
            } else if (key == "sp_touch_haptics") {
                hapticsEnabled = sp.getBoolean("sp_touch_haptics", true)
            } else if (key == VelunaraMaterialShapes.PREF_EXPRESSIVE_SHAPES_ENABLED) {
                expressiveShapesState = sp.getBoolean(VelunaraMaterialShapes.PREF_EXPRESSIVE_SHAPES_ENABLED, true)
            } else if (key == com.velunara.browser.ui.components.VelunaraHeaderState.PREF_EXPRESSIVE_HEADER_ENABLED) {
                expressiveHeaderState = sp.getBoolean(com.velunara.browser.ui.components.VelunaraHeaderState.PREF_EXPRESSIVE_HEADER_ENABLED, true)
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val fontAccent = remember(fontState.accentMode, colorScheme) {
        VelunaraFontAccentColors.resolve(fontState.accentMode, colorScheme)
    }
    val effectiveTypography = remember(fontState, fontAccent) {
        VariableFontFactory.createTypography(fontState).withFontAccent(fontAccent)
    }

    val reduceMotion = com.velunara.browser.ui.components.rememberReduceMotion()

    val corners = layoutSettingsState.cornersSize
    val expressiveShapes = remember(expressiveShapesState, layoutSettingsState.shapeType, corners) {
        val type = layoutSettingsState.shapeType
        fun c(dp: Int) = type.cornerShape(dp.dp, multiplier = corners)
        if (expressiveShapesState) {
            val radii = VelunaraDesignTokens.expressiveRadii
            Shapes(extraSmall = c(radii[0]), small = c(radii[1]), medium = c(radii[2]), large = c(radii[3]), extraLarge = c(radii[4]))
        } else {
            Shapes(extraSmall = c(4), small = c(8), medium = c(12), large = c(16), extraLarge = c(28))
        }
    }

    val baseMotion = if (reduceMotion) com.velunara.browser.ui.components.VelunaraInstantMotionScheme
    else androidx.compose.material3.MotionScheme.expressive()
    val motion = remember(baseMotion, layoutSettingsState.motionDurationScale, reduceMotion) {
        val scale = layoutSettingsState.motionDurationScale
        if (reduceMotion || scale == 1f) baseMotion
        else com.velunara.browser.ui.theme.layout.ScaledMotionScheme(baseMotion, scale)
    }

    CompositionLocalProvider(
        com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper provides wallpaper,
        com.velunara.browser.ui.glass.LocalVelunaraGlassRevision provides glassRevision,
        LocalVelunaraBlurEffectEnabled provides blurEffectEnabled,
        LocalExpressiveShapesEnabled provides expressiveShapesState,
        com.velunara.browser.ui.theme.layout.LocalVelunaraLayoutSettings provides layoutSettingsState,
        LocalVelunaraShapes provides VelunaraShapes,
        LocalVelunaraFontAccent provides fontAccent,
        com.velunara.browser.haptics.LocalHapticEnabled provides hapticsEnabled,
        com.velunara.browser.haptics.LocalVibrationIntensity provides com.velunara.browser.haptics.VibrationIntensity.LIGHT,
        androidx.compose.ui.platform.LocalHapticFeedback provides hapticFeedback
    ) {
        androidx.compose.material3.MaterialExpressiveTheme(
            colorScheme = colorScheme,
            shapes = expressiveShapes,
            motionScheme = motion,
            typography = effectiveTypography,
            content = { com.velunara.browser.ui.selection.VelunaraTextToolbarProvider(content) }
        )
    }
}

private class VelunaraHapticFeedback(private val context: Context) : androidx.compose.ui.hapticfeedback.HapticFeedback {
    // Only a long-press (a threshold event) vibrates. Text-handle drags, typing and every other
    // framework haptic are silenced; components call VelunaraHapticEngine.selectionChanged /
    // thresholdCrossed directly for real state changes.
    override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
        if (hapticFeedbackType == androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress) {
            com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).thresholdCrossed(context)
        }
    }
}
