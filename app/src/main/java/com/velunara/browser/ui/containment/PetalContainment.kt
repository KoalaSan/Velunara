package com.velunara.browser.ui.containment

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraIconAccent
import com.velunara.browser.ui.theme.VelunaraIconBadge

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxSize
import com.velunara.browser.ui.glass.liveGlassWallpaper
import com.velunara.browser.ui.glass.recordGlassWallpaper
import com.velunara.browser.ui.glass.captureGlassWallpaper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.velunara.browser.ui.theme.layout.cornerShape
import com.velunara.browser.ui.theme.layout.pillShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.VelunaraText
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.preference.PreferenceManager
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ChipColors
import com.velunara.browser.haptics.VelunaraHapticEngine
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper
import com.velunara.browser.ui.glass.LocalVelunaraGlassRevision
import com.velunara.browser.ui.glass.velunaraGlassPanel
import com.velunara.browser.ui.glass.glassPressOverlay
import com.velunara.browser.ui.glass.glassPressScale
import androidx.compose.material3.Icon

enum class VelunaraGroupPosition { SINGLE, TOP, MIDDLE, BOTTOM }

val LocalVelunaraSectionHighlighted = compositionLocalOf { false }

// Direct non-composable check for Liquid Glass UI enabled status. Safe to use from Android Dialog windows, callbacks, and non-Compose contexts.
fun isLiquidGlassMaster(sp: android.content.SharedPreferences): Boolean {
    return sp.getBoolean("sp_liquid_glass_enabled", false) ||
        sp.getString("sp_ui_experience", null) == com.velunara.browser.ui.theme.layout.UiExperience.LIQUID_GLASS.key
}

internal fun defaultGlassComponentValue(context: android.content.Context, componentKey: String): Boolean =
    if (componentKey == "sp_liquid_glass_address_bar" || componentKey == "sp_liquid_glass_bottom_nav") {
        com.velunara.browser.ui.glass.GeckoGlassBackend.defaultBarGlassEnabled(context)
    } else {
        true
    }

fun isLiquidGlassDirect(context: android.content.Context, componentKey: String = "sp_liquid_glass_containments"): Boolean {
    val sp = PreferenceManager.getDefaultSharedPreferences(context)
    return isLiquidGlassMaster(sp) && sp.getBoolean(componentKey, defaultGlassComponentValue(context, componentKey))
}

// Checks whether Liquid Glass UI is enabled system-wide.
@Composable
fun isLiquidGlassEnabled(componentKey: String = "sp_liquid_glass_containments"): Boolean {
    return com.velunara.browser.ui.glass.LocalGlassPrefs.current.isEnabled(componentKey)
}

// Specular highlight, frosted refraction gradient, and chromatic reflection border for Liquid Glass containments.
@Composable
fun Modifier.liquidGlassChrome(
    shape: Shape,
    enabled: Boolean = true,
    sheenIntensity: Float = 0.60f,
    tintColor: Color = Color.Unspecified,
    // Explicit sibling backdrop for headers; otherwise use the theme's shared wallpaper.
    // The caller keeps its container transparent when either source is available.
    backdrop: VelunaraBackdrop? = null,
    isDark: Boolean = false,
    alphaOverride: Float? = null,
    sheenOverride: Float? = null,
    refractionOverride: Float? = null,
    refractionWidthOverride: Float? = null,
    // Kyant's press effects (swell + a light under the finger) for tappable glass.
    pressFx: Boolean = false
): Modifier {
    val fx = com.velunara.browser.ui.glass.rememberGlassFx()
    val masterOn = com.velunara.browser.ui.glass.LocalGlassPrefs.current.masterEnabled
    val press = if (pressFx && enabled && masterOn && fx.any) {
        com.velunara.browser.ui.glass.rememberGlassPress(fx)
    } else null
    val scaled = if (press != null) this.glassPressScale(press, 8f) else this
    val glass = scaled.liquidGlassChromeBase(
        shape, enabled, sheenIntensity, tintColor, backdrop, isDark,
        alphaOverride, sheenOverride, refractionOverride, refractionWidthOverride
    )
    return if (press != null) glass.glassPressOverlay(press, shape) else glass
}

@Composable
private fun Modifier.liquidGlassChromeBase(
    shape: Shape,
    enabled: Boolean,
    sheenIntensity: Float,
    tintColor: Color,
    backdrop: VelunaraBackdrop?,
    isDark: Boolean,
    alphaOverride: Float?,
    sheenOverride: Float?,
    refractionOverride: Float?,
    refractionWidthOverride: Float?
): Modifier {
    // Read first, on every path: any liquid-glass pref change (master toggle, sliders)
    // must recompose headers using the backdrop path too, not just wallpaper panels.
    LocalVelunaraGlassRevision.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = PreferenceManager.getDefaultSharedPreferences(context)
    val tuning = com.velunara.browser.ui.glass.rememberRefractionTuning(refractionOverride, refractionWidthOverride)
    val masterGlass = isLiquidGlassMaster(sp)
    if (!enabled || !masterGlass) return this
    // See liquidGlass(): never drop to a flat fill mid-transition, that causes the glass flash.
    if (com.velunara.browser.motion.MotionGate.isLowEndDevice(context)) {
        val dark = isDark || (MaterialTheme.colorScheme.background.luminance() < .5f)
        val tint = if (tintColor != Color.Unspecified) tintColor else MaterialTheme.colorScheme.surfaceContainerHigh
        val fillAlpha = if (dark) 0.50f else 0.65f
        val effectiveSheen = (sheenOverride ?: sheenIntensity).coerceIn(0f, 1f)
        return this.background(tint.copy(alpha = fillAlpha), shape)
            .liquidGlassSheen(shape, effectiveSheen, tintColor)
    }
    val backdropOpacity = (alphaOverride ?: sp.getFloat("sp_liquid_glass_alpha", .70f)).coerceIn(.10f, .95f)
    if (backdrop != null && velunaraRealGlassSupported) {
        val dark = isDark || (MaterialTheme.colorScheme.background.luminance() < .5f)
        val effectiveSheen = sheenOverride ?: sheenIntensity
        return this.velunaraRealGlass(backdrop, shape, dark, tuning, backdropOpacity, com.velunara.browser.ui.glass.readGlassBlurDp(sp))
            .liquidGlassSheen(shape, effectiveSheen, tintColor)
    }
    val wp = LocalVelunaraGlassWallpaper.current
    if (backdrop == null && wp != null) {
        val dark = MaterialTheme.colorScheme.background.luminance() < .5f
        val opacity = backdropOpacity
        val tint = if (tintColor != Color.Unspecified) tintColor else MaterialTheme.colorScheme.surfaceContainerHigh
        val sheen = (sheenOverride ?: sp.getFloat("sp_liquid_glass_sheen", .60f)).coerceIn(0f, 1f)
        // Authentic physical liquid glass: alpha directly modulates translucency vs opacity.
        // At 0.10, glass is ultra-clear; at 0.95, it is milky dense frosted glass.
        val baseAlpha = if (dark) 0.14f + (opacity * 0.40f) else 0.18f + (opacity * 0.50f)
        return this.velunaraGlassPanel(
            shape = shape,
            tint = tint.copy(alpha = baseAlpha.coerceIn(0f, 0.96f)),
            edge = (sheen / 0.60f).coerceIn(0f, 2.5f),
            refractionOverride = tuning.strength,
            refractionWidthOverride = tuning.width
        )
    }
    val effectiveSheen = sheenOverride ?: sheenIntensity
    if (backdrop == null) {
        val dark = MaterialTheme.colorScheme.background.luminance() < .5f
        val tint = if (tintColor != Color.Unspecified) tintColor else MaterialTheme.colorScheme.surfaceContainerHigh
        val baseAlpha = if (dark) 0.14f + (backdropOpacity * 0.40f) else 0.18f + (backdropOpacity * 0.50f)
        return this.background(tint.copy(alpha = baseAlpha.coerceIn(0f, 0.96f)), shape)
            .liquidGlassSheen(shape, effectiveSheen, tintColor)
    }
    return this.velunaraRealGlass(backdrop, shape, isDark, tuning, backdropOpacity, com.velunara.browser.ui.glass.readGlassBlurDp(sp))
        .liquidGlassSheen(shape, effectiveSheen, tintColor)
}

// Specular highlight + rim stroke only (the original Velunara "glass" look).
private fun Modifier.liquidGlassSheen(
    shape: Shape,
    sheenIntensity: Float,
    tintColor: Color
): Modifier = this.drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = when (outline) {
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }

    // 1. Soft top specular reflection sheen + subtle caustic gradient
    clipPath(path) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = (0.16f * sheenIntensity).coerceIn(0f, 1f)),
                0.35f to Color.White.copy(alpha = (0.04f * sheenIntensity).coerceIn(0f, 1f)),
                0.70f to Color.Transparent,
                1f to (if (tintColor != Color.Unspecified) tintColor.copy(alpha = 0.05f * sheenIntensity) else Color.White.copy(alpha = 0.02f * sheenIntensity)),
                startY = 0f,
                endY = size.height,
            ),
        )
    }

    // 2. High-precision dual-angle chromatic rim reflection stroke (light incident from top-left)
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            0f to Color.White.copy(alpha = (0.48f * sheenIntensity).coerceIn(0f, 1f)),
            0.30f to (if (tintColor != Color.Unspecified) tintColor.copy(alpha = (0.28f * sheenIntensity).coerceIn(0f, 1f)) else Color.White.copy(alpha = (0.15f * sheenIntensity).coerceIn(0f, 1f))),
            0.70f to Color.White.copy(alpha = (0.06f * sheenIntensity).coerceIn(0f, 1f)),
            1f to Color.White.copy(alpha = (0.24f * sheenIntensity).coerceIn(0f, 1f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        style = Stroke(width = 1.15.dp.toPx()),
    )
}

@Composable
fun velunaraGroupSurfaceColor(
    enableLiquidGlass: Boolean = isLiquidGlassEnabled("sp_liquid_glass_containments"),
): Color {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val isGlass = enableLiquidGlass
    LocalVelunaraGlassRevision.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    if (isGlass && LocalVelunaraGlassWallpaper.current?.ready == true) {
        return if (LocalVelunaraSectionHighlighted.current) MaterialTheme.colorScheme.primaryContainer.copy(alpha = .45f) else Color.Transparent
    }
    val glassAlpha = if (isGlass) sp.getFloat("sp_liquid_glass_alpha", 0.70f).coerceIn(0.10f, 0.95f) else 1f
    val baseGlassColor = if (dark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (0.10f + glassAlpha * 0.45f).coerceIn(0f, 0.95f))
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = (0.45f + glassAlpha * 0.45f).coerceIn(0f, 0.95f))
    }

    val target = when {
        LocalVelunaraSectionHighlighted.current -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        isGlass -> baseGlassColor
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val color by animateColorAsState(target, animationSpec = VelunaraSpring.calm(), label = "velunaraGroupSurface")
    return color
}

@Composable
fun velunaraSheenIntensity(key: String = "sp_liquid_glass_sheen", default: Float = 0.35f): Float {
    LocalVelunaraGlassRevision.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    return sp.getFloat(key, default).coerceIn(0f, 1f)
}

/**
 * Same corners as [velunaraGroupShape], but the four radii animate when a row's position in its group changes
 * (rows added/removed, a row becoming first/last). Nothing animates on first composition.
 * Radii are clamped at 0 so a spring overshoot can never produce a negative corner.
 */
@Composable
fun rememberVelunaraGroupShape(position: VelunaraGroupPosition): androidx.compose.foundation.shape.CornerBasedShape {
    val target = velunaraGroupShape(position)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val spec = androidx.compose.material3.MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val probe = androidx.compose.ui.geometry.Size(1000f, 1000f)
    fun corner(c: androidx.compose.foundation.shape.CornerSize) = with(density) { c.toPx(probe, density).toDp() }
    val topStart by androidx.compose.animation.core.animateDpAsState(corner(target.topStart), spec, label = "groupTopStart")
    val topEnd by androidx.compose.animation.core.animateDpAsState(corner(target.topEnd), spec, label = "groupTopEnd")
    val bottomEnd by androidx.compose.animation.core.animateDpAsState(corner(target.bottomEnd), spec, label = "groupBottomEnd")
    val bottomStart by androidx.compose.animation.core.animateDpAsState(corner(target.bottomStart), spec, label = "groupBottomStart")
    // Radii already include the live corner multiplier (see velunaraGroupShape), so draw them 1:1.
    return com.velunara.browser.ui.theme.layout.VelunaraLayoutState.settings.containmentShapeType.cornerShape(
        topStart = topStart.coerceAtLeast(0.dp),
        topEnd = topEnd.coerceAtLeast(0.dp),
        bottomEnd = bottomEnd.coerceAtLeast(0.dp),
        bottomStart = bottomStart.coerceAtLeast(0.dp),
        multiplier = 1f,
    )
}

/**
 * Corner radii for a row at [position] in a group, drawn in the user's chosen shape style and scaled by
 * the live corner size. Reads snapshot state, so every caller recomposes when the style/size changes.
 */
fun velunaraGroupShape(position: VelunaraGroupPosition): androidx.compose.foundation.shape.CornerBasedShape {
    val type = com.velunara.browser.ui.theme.layout.VelunaraLayoutState.settings.containmentShapeType
    val m = com.velunara.browser.ui.theme.layout.VelunaraLayoutState.containmentCorners
    return when (position) {
        VelunaraGroupPosition.SINGLE -> type.cornerShape(28.dp, multiplier = m)
        VelunaraGroupPosition.TOP -> type.cornerShape(28.dp, 28.dp, 6.dp, 6.dp, m)
        VelunaraGroupPosition.MIDDLE -> type.cornerShape(6.dp, multiplier = m)
        VelunaraGroupPosition.BOTTOM -> type.cornerShape(6.dp, 6.dp, 28.dp, 28.dp, m)
    }
}

/**
 * Containment's own uniform-radius shape: the containment shape style (own or inherited from the app-wide
 * Shapes Type) scaled by the containment corner size. Reads snapshot state, so callers recompose on change.
 */
fun velunaraContainmentShape(radius: Dp): androidx.compose.foundation.shape.CornerBasedShape {
    return com.velunara.browser.ui.theme.layout.VelunaraLayoutState.settings.containmentShapeType.cornerShape(
        radius, multiplier = com.velunara.browser.ui.theme.layout.VelunaraLayoutState.containmentCorners,
    )
}

// Shape for chips and other small containment controls (14dp base radius).
fun velunaraChipShape(): Shape = velunaraContainmentShape(14.dp)

/**
 * Shape of every containment icon container. Picks a Material 3 Expressive polygon (cookie, sunny, flower,
 * clover...) when the user chose one in Appearance > Containment shapes, otherwise the classic 14dp tile in
 * the containment shape style.
 */
/**
 * When set, every icon badge below it uses this key to pick its shape, so a whole screen shows one
 * consistent badge shape instead of a different random shape per icon.
 */
val LocalVelunaraBadgeShapeKey = androidx.compose.runtime.compositionLocalOf<Any?> { null }

fun resolveBadgeShape(
    badgeShape: com.velunara.browser.ui.theme.layout.VelunaraBadgeShape,
    type: com.velunara.browser.ui.theme.layout.VelunaraShapeType,
    cornerMultiplier: Float,
    key: Any?
): Shape {
    val effectiveKey = key ?: "velunara_badge_default"
    val seed = Math.abs(effectiveKey.hashCode())
    return badgeShape.shape(type, cornerMultiplier, seed)
}

@androidx.compose.runtime.Composable
fun velunaraBadgeShape(key: Any? = null): Shape {
    val state = com.velunara.browser.ui.theme.layout.VelunaraLayoutState
    // Deterministic per icon: seeded by the icon's name/key when known; otherwise a stable
    // default seed so shapes never randomly change or flicker between launches.
    val effectiveKey = LocalVelunaraBadgeShapeKey.current ?: key ?: "velunara_badge_default"
    return resolveBadgeShape(state.settings.badgeShape, state.settings.containmentShapeType, state.containmentCorners, effectiveKey)
}

fun velunaraGroupPositionFor(index: Int, count: Int): VelunaraGroupPosition = when {
    count <= 1 -> VelunaraGroupPosition.SINGLE
    index == 0 -> VelunaraGroupPosition.TOP
    index == count - 1 -> VelunaraGroupPosition.BOTTOM
    else -> VelunaraGroupPosition.MIDDLE
}

@Composable
fun VelunaraGroup(rowCount: Int, modifier: Modifier = Modifier, content: @Composable (Int, VelunaraGroupPosition) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(rowCount) { index -> content(index, velunaraGroupPositionFor(index, rowCount)) }
    }
}

@Composable
fun rememberVelunaraGroupPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = VelunaraSpring.quick(),
        label = "velunaraGroupPressScale",
    )
    return scale
}

enum class VelunaraBadgeVariant {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    SURFACE_TONAL,
    OUTLINE,
    ERROR;

    fun toAccent(): VelunaraIconAccent = when (this) {
        PRIMARY -> VelunaraIconAccent.PRIMARY
        SECONDARY -> VelunaraIconAccent.SECONDARY
        TERTIARY -> VelunaraIconAccent.TERTIARY
        SURFACE_TONAL, OUTLINE -> VelunaraIconAccent.NEUTRAL
        ERROR -> VelunaraIconAccent.ERROR
    }
}

@Composable
fun VelunaraBadgeVariant.colors(): Pair<Color, Color> = toAccent().resolveColors(MaterialTheme.colorScheme)

@Composable
fun VelunaraGroupIconBadge(
    icon: ImageVector,
    variant: VelunaraBadgeVariant,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    shape: Shape = velunaraBadgeShape(icon.name),
) {
    VelunaraIconBadge(
        icon = icon,
        accent = variant.toAccent(),
        modifier = modifier,
        size = size,
        iconSize = iconSize,
        shape = shape
    )
}

@Composable
fun VelunaraGroupIconBadge(
    painter: Painter,
    variant: VelunaraBadgeVariant,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    shape: Shape = velunaraBadgeShape("painter_badge"),
) {
    VelunaraIconBadge(
        painter = painter,
        accent = variant.toAccent(),
        shapeKey = "painter_badge",
        modifier = modifier,
        size = size,
        iconSize = iconSize,
        shape = shape
    )
}

@Composable
fun VelunaraGroupIconBadge(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Box(modifier.size(size).clip(velunaraBadgeShape(icon.name)).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun VelunaraGroupIconBadge(
    painter: Painter,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Box(modifier.size(size).clip(velunaraBadgeShape("painter_badge")).background(container), contentAlignment = Alignment.Center) {
        Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun VelunaraGroupIconBadge(
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.size(size).clip(shape).background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides contentColor) {
            Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) { content() }
        }
    }
}

@Composable
fun VelunaraGroupRow(
    icon: ImageVector,
    title: String,
    position: VelunaraGroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    danger: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val activeSurfaceColor = velunaraGroupSurfaceColor()
    val disabledContainerColor = if (isGlass) {
        activeSurfaceColor.copy(alpha = (activeSurfaceColor.alpha * 0.7f).coerceAtLeast(0.12f))
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = activeSurfaceColor,
            disabledContainerColor = disabledContainerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            VelunaraGroupIconBadge(icon, iconContainer, iconTint)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(
                    title,
                    style = VelunaraText.rowTitle,
                    color = if (danger) MaterialTheme.colorScheme.error else Color.Unspecified
                )
                subtitle?.let { Text(it, style = VelunaraText.rowSubtitle) }
            }
            if (trailing != null) trailing() else Icon(Icons.Rounded.ChevronRight, null,
                tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun VelunaraGroupToggleRow(
    icon: ImageVector, title: String, subtitle: String? = null, checked: Boolean,
    onCheckedChange: (Boolean) -> Unit, position: VelunaraGroupPosition = VelunaraGroupPosition.SINGLE, modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconContainer: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    VelunaraGroupRow(icon, title, position, { if (enabled) onCheckedChange(!checked) }, modifier.alpha(if (enabled) 1f else 0.38f), subtitle, iconContainer, iconTint, enabled = enabled,
        trailing = { com.velunara.browser.ui.components.IconSwitch(checked = checked, icon = Icons.Rounded.Check, onCheckedChange = if (enabled) onCheckedChange else null, enabled = enabled) })
}

@Composable
fun VelunaraGroupControlRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: VelunaraGroupPosition,
    leadingIcon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: VelunaraBadgeVariant = VelunaraBadgeVariant.PRIMARY,
) {
    val (containerColor, contentColor) = variant.colors()
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val activeSurfaceColor = velunaraGroupSurfaceColor()
    val disabledContainerColor = if (isGlass) {
        activeSurfaceColor.copy(alpha = (activeSurfaceColor.alpha * 0.7f).coerceAtLeast(0.12f))
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
    Card(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = activeSurfaceColor,
            disabledContainerColor = disabledContainerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                VelunaraGroupIconBadge(
                    shape = velunaraBadgeShape(),
                    containerColor = containerColor,
                    contentColor = contentColor,
                ) { leadingIcon() }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(
                    title,
                    style = VelunaraText.rowTitle,
                    color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = VelunaraText.rowSubtitle,
                        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    )
                }
            }
            com.velunara.browser.ui.components.IconSwitch(
                checked = checked,
                icon = Icons.Rounded.Check,
                onCheckedChange = { if (enabled) onCheckedChange(it) },
                enabled = enabled,
            )
        }
    }
}

@Composable
fun VelunaraGroupNavigationRow(
    title: String,
    subtitle: String,
    position: VelunaraGroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    variant: VelunaraBadgeVariant = VelunaraBadgeVariant.PRIMARY,
) {
    val (containerColor, contentColor) = variant.colors()
    VelunaraGroupListRow(
        position = position,
        onClick = { if (enabled) onClick() },
        modifier = modifier.alpha(if (enabled) 1f else 0.38f),
        leading = {
            if (leadingIcon != null) VelunaraGroupIconBadge(
                shape = velunaraBadgeShape(),
                containerColor = containerColor,
                contentColor = contentColor,
            ) { leadingIcon() }
            else VelunaraGroupIconBadge(Icons.Rounded.Settings, variant = variant)
        },
        content = {
            Text(title, style = VelunaraText.rowTitle)
            if (subtitle.isNotBlank()) Text(subtitle, style = VelunaraText.rowSubtitle)
        },
        trailing = trailingIcon ?: { Icon(Icons.Rounded.ChevronRight, null, tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)) },
    )
}

@Composable
fun VelunaraGroupToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: VelunaraGroupPosition,
    leadingIcon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val activeSurfaceColor = velunaraGroupSurfaceColor()
    val disabledContainerColor = if (isGlass) {
        activeSurfaceColor.copy(alpha = (activeSurfaceColor.alpha * 0.7f).coerceAtLeast(0.12f))
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
    Card(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = activeSurfaceColor,
            disabledContainerColor = disabledContainerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            leadingIcon()
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(title, style = VelunaraText.rowTitle)
                subtitle?.let { Text(it, style = VelunaraText.rowSubtitle) }
            }
            com.velunara.browser.ui.components.IconSwitch(
                checked = checked,
                icon = Icons.Rounded.Check,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun VelunaraSettingsToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    position: VelunaraGroupPosition = VelunaraGroupPosition.SINGLE,
    modifier: Modifier = Modifier,
    // When set, the badge uses this variant's colours (like the Settings hub / Account rows) instead of the on/off colours.
    variant: VelunaraBadgeVariant? = null,
    // Optional small label drawn right after the title (for example a "Beta" badge).
    titleSuffix: (@Composable () -> Unit)? = null,
    // Optional custom shape (such as an animated morph shape) for the leading icon badge.
    badgeShape: Shape? = null,
    // Controls whether Liquid Glass chrome & translucent surface are active for this row.
    enableLiquidGlass: Boolean = isLiquidGlassEnabled("sp_liquid_glass_containments"),
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = enableLiquidGlass
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val variantColors = variant?.colors()
    val badgeContainer = variantColors?.first ?: if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val badgeTint = variantColors?.second ?: if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val activeSurfaceColor = velunaraGroupSurfaceColor(enableLiquidGlass = isGlass)
    val disabledContainerColor = if (isGlass) {
        activeSurfaceColor.copy(alpha = (activeSurfaceColor.alpha * 0.7f).coerceAtLeast(0.12f))
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
    Card(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = activeSurfaceColor,
            disabledContainerColor = disabledContainerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (badgeShape != null) {
                VelunaraGroupIconBadge(
                    shape = badgeShape,
                    containerColor = badgeContainer,
                    contentColor = badgeTint,
                    iconSize = 22.dp,
                ) {
                    Icon(icon, contentDescription = null, tint = badgeTint, modifier = Modifier.size(22.dp))
                }
            } else {
                VelunaraGroupIconBadge(icon, badgeContainer, badgeTint)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        title,
                        style = VelunaraText.rowTitle,
                        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    titleSuffix?.invoke()
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = VelunaraText.rowSubtitle,
                        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    )
                }
            }
            com.velunara.browser.ui.components.IconSwitch(
                checked = checked,
                icon = icon,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun VelunaraSettingsToggleRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    position: VelunaraGroupPosition = VelunaraGroupPosition.SINGLE,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val badgeContainer = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val badgeTint = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val activeSurfaceColor = velunaraGroupSurfaceColor()
    val disabledContainerColor = if (isGlass) {
        activeSurfaceColor.copy(alpha = (activeSurfaceColor.alpha * 0.7f).coerceAtLeast(0.12f))
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    }
    Card(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = activeSurfaceColor,
            disabledContainerColor = disabledContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VelunaraGroupIconBadge(
                painter = painterResource(iconRes),
                container = badgeContainer,
                tint = badgeTint
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(
                    title,
                    style = VelunaraText.rowTitle,
                    color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = VelunaraText.rowSubtitle,
                        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    )
                }
            }
            com.velunara.browser.ui.components.VelunaraSwitch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun VelunaraGroupListRow(
    position: VelunaraGroupPosition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    minHeight: Dp = 70.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    leading: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val haptics = LocalHapticFeedback.current
    val selectedColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    val rowContainerColor = when {
        LocalVelunaraSectionHighlighted.current -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        selected -> selectedColor
        else -> velunaraGroupSurfaceColor()
    }
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = rowContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = if (isGlass) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true)
            .combinedClickable(interactionSource = source, indication = ripple(), onClick = onClick, onLongClick = onLongClick?.let { { haptics.performHapticFeedback(HapticFeedbackType.LongPress); it() } })
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = minHeight).padding(contentPadding), verticalAlignment = Alignment.CenterVertically) {
            leading(); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f).padding(end = 6.dp), content = content); trailing?.invoke()
        }
    }
}

@Composable
fun VelunaraSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), style = VelunaraText.sectionHeader)
}

data class VelunaraConnectedButtonItem(val label: String, val icon: ImageVector? = null, val selected: Boolean = false)

fun velunaraConnectedShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(50.dp)
    index == 0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
fun VelunaraConnectedButtonGroup(
    items: List<VelunaraConnectedButtonItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val hapticContext = androidx.compose.ui.platform.LocalContext.current
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    var clickedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(clickedIndex) {
        if (clickedIndex != null) {
            delay(240L)
            clickedIndex = null
        }
    }

    val currentActiveIndex = pressedIndex ?: clickedIndex

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val selected = item.selected || (selectedIndex >= 0 && index == selectedIndex)
            val shape = velunaraConnectedShape(index, items.size)
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            LaunchedEffect(isPressed) {
                if (isPressed) {
                    pressedIndex = index
                } else if (pressedIndex == index) {
                    pressedIndex = null
                }
            }

            val targetWeight = when (currentActiveIndex) {
                null -> 1f
                index -> 1.15f
                else -> 0.88f
            }

            val animatedWeight by animateFloatAsState(
                targetValue = targetWeight,
                animationSpec = com.velunara.browser.ui.components.VelunaraSpring.quick(),
                label = "connectedButtonWeight"
            )

            Surface(
                onClick = {
                    clickedIndex = index
                    if (!selected) com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(hapticContext).selectionChanged(hapticContext)
                    onSelect(index)
                },
                modifier = Modifier
                    .weight(animatedWeight)
                    .defaultMinSize(minHeight = com.velunara.browser.ui.theme.VelunaraDesignTokens.touchTarget.dp),
                shape = shape,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                border = null,
                interactionSource = interactionSource
            ) {
                val compact = items.size >= 3
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = com.velunara.browser.ui.theme.VelunaraDesignTokens.touchTarget.dp)
                        .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item.icon?.let {
                        Icon(it, null, Modifier.size(if (compact) 16.dp else 18.dp))
                        Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
                    }
                    Text(
                        text = item.label,
                        style = (if (compact) VelunaraText.tabLabel else VelunaraText.chip).copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun VelunaraFloatingToolbar(modifier: Modifier = Modifier, elevation: Dp = 6.dp, content: @Composable RowScope.() -> Unit) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_address_bar") || isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val toolbarShape = ExpressiveButtonShape
    Surface(
        modifier = modifier.clip(toolbarShape).liquidGlassChrome(shape = toolbarShape, enabled = isGlass, sheenIntensity = sheen),
        shape = toolbarShape.shadowShape,
        color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = if (isGlass) 0.dp else elevation,
        shadowElevation = if (isGlass) 0.dp else elevation
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/**
 * Backdrop recorder for sheets: records the live app window (or a snapshot / pattern fallback)
 * into [wallpaper] so every glass panel inside the sheet can frost + refract it. Draws nothing.
 */
@Composable
internal fun VelunaraSheetGlassBackdrop(
    wallpaper: com.velunara.browser.ui.glass.VelunaraGlassWallpaper,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val hostSource = com.velunara.browser.ui.glass.LocalVelunaraGlassSource.current
    val liveSource = remember(context, hostSource) {
        if (hostSource != null) return@remember hostSource
        var c: android.content.Context? = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        (c as? android.app.Activity)?.let { act ->
            act.findViewById<android.view.View>(com.velunara.browser.R.id.main)
                ?: act.findViewById<android.view.View>(android.R.id.content)
        }
    }
    val frameTick = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(liveSource) {
        if (liveSource != null) {
            while (true) { androidx.compose.runtime.withFrameNanos { frameTick.longValue = it } }
        }
    }
    val snapshot = remember { com.velunara.browser.predictive.VelunaraContentSnapshot.current }
    if (liveSource != null) {
        Box(modifier.liveGlassWallpaper(wallpaper, liveSource) { frameTick.longValue })
    } else if (snapshot != null && !snapshot.isRecycled) {
        Box(modifier.recordGlassWallpaper(wallpaper)) {
            androidx.compose.foundation.Image(
                bitmap = snapshot.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }
    } else {
        Box(modifier.captureGlassWallpaper(wallpaper)) {
            com.velunara.browser.ui.components.VelunaraBloomBackground(pageSeed = "glass_containment", modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Glass bottom sheet. The glass panel lives INSIDE the sheet content (not on the outer modifier,
 * which sits outside the sheet's slide offset and drew a ghost panel at the top of the screen).
 * The sheet owns a live backdrop so every card inside refracts the app window in real time.
 * Set [ownsGlassBackdrop] = false only if the caller provides its own LocalVelunaraGlassWallpaper.
 */
// VelunaraSheet has been relocated to VelunaraTransientSurfaces.kt as part of the shared transient surfaces unification.

@Composable
fun VelunaraFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = velunaraChipShape(),
    colors: SelectableChipColors? = null,
    border: BorderStroke? = null,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlassReady = isGlass && wallpaper?.ready == true
    val context = androidx.compose.ui.platform.LocalContext.current
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified
    ) {
        FilterChip(
            selected = selected,
            onClick = {
                try {
                    com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                } catch (_: Exception) {}
                onClick()
            },
            label = label,
            modifier = modifier.then(
                if (isGlass) Modifier.liquidGlassChrome(
                    shape = shape,
                    enabled = true,
                    sheenIntensity = if (selected) 0.65f else 0.35f,
                    pressFx = true
                ) else Modifier
            ),
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            colors = colors ?: FilterChipDefaults.filterChipColors(
                containerColor = if (isGlass) {
                    if (isGlassReady) Color.Transparent else velunaraGroupSurfaceColor()
                } else MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = if (isGlass) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else MaterialTheme.colorScheme.primaryContainer,
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
            ),
            border = if (isGlass) {
                BorderStroke(
                    0.75.dp,
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else Color.White.copy(alpha = 0.18f)
                )
            } else border
        )
    }
}

@Composable
fun VelunaraAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = velunaraChipShape(),
    colors: ChipColors? = null,
    border: BorderStroke? = null,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlassReady = isGlass && wallpaper?.ready == true
    val context = androidx.compose.ui.platform.LocalContext.current
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified
    ) {
        AssistChip(
            onClick = {
                try {
                } catch (_: Exception) {}
                onClick()
            },
            label = label,
            modifier = modifier.then(
                if (isGlass) Modifier.liquidGlassChrome(
                    shape = shape,
                    enabled = true,
                    sheenIntensity = 0.40f,
                    pressFx = true
                ) else Modifier
            ),
            enabled = enabled,
            leadingIcon = leadingIcon,
            shape = shape,
            colors = colors ?: AssistChipDefaults.assistChipColors(
                containerColor = if (isGlass) {
                    if (isGlassReady) Color.Transparent else velunaraGroupSurfaceColor()
                } else MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface
            ),
            border = if (isGlass) {
                BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
            } else border
        )
    }
}

@Composable
fun VelunaraSuggestionChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null,
    shape: Shape = velunaraChipShape(),
    colors: ChipColors? = null,
    border: BorderStroke? = null,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlassReady = isGlass && wallpaper?.ready == true
    val context = androidx.compose.ui.platform.LocalContext.current
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified
    ) {
        SuggestionChip(
            onClick = {
                try {
                } catch (_: Exception) {}
                onClick()
            },
            label = label,
            modifier = modifier.then(
                if (isGlass) Modifier.liquidGlassChrome(
                    shape = shape,
                    enabled = true,
                    sheenIntensity = 0.35f,
                    pressFx = true
                ) else Modifier
            ),
            enabled = enabled,
            icon = icon,
            shape = shape,
            colors = colors ?: SuggestionChipDefaults.suggestionChipColors(
                containerColor = if (isGlass) {
                    if (isGlassReady) Color.Transparent else velunaraGroupSurfaceColor()
                } else MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface
            ),
            border = if (isGlass) {
                BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
            } else border
        )
    }
}

@Composable
fun VelunaraInputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = velunaraChipShape(),
    colors: SelectableChipColors? = null,
    border: BorderStroke? = null,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlassReady = isGlass && wallpaper?.ready == true
    val context = androidx.compose.ui.platform.LocalContext.current
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified
    ) {
        InputChip(
            selected = selected,
            onClick = {
                try {
                    com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                } catch (_: Exception) {}
                onClick()
            },
            label = label,
            modifier = modifier.then(
                if (isGlass) Modifier.liquidGlassChrome(
                    shape = shape,
                    enabled = true,
                    sheenIntensity = if (selected) 0.65f else 0.35f,
                    pressFx = true
                ) else Modifier
            ),
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = shape,
            colors = colors ?: InputChipDefaults.inputChipColors(
                containerColor = if (isGlass) {
                    if (isGlassReady) Color.Transparent else velunaraGroupSurfaceColor()
                } else MaterialTheme.colorScheme.surfaceContainerLow,
                selectedContainerColor = if (isGlass) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else MaterialTheme.colorScheme.primaryContainer,
                labelColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            ),
            border = if (isGlass) {
                BorderStroke(
                    0.75.dp,
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else Color.White.copy(alpha = 0.18f)
                )
            } else (border ?: InputChipDefaults.inputChipBorder(enabled = enabled, selected = selected))
        )
    }
}

@Composable
fun VelunaraSelectableOptionCard(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    subtitle: String? = null, leading: (@Composable () -> Unit)? = null) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val cardShape = velunaraContainmentShape(24.dp)
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val defaultContainer = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh
    val container by animateColorAsState(if (selected) MaterialTheme.colorScheme.primaryContainer else defaultContainer, animationSpec = VelunaraSpring.quick(), label = "velunaraOptionContainer")
    val border = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().scale(scale).liquidGlassChrome(shape = cardShape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
        shape = cardShape,
        color = container,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = source,
        border = if (selected) BorderStroke(2.dp, border) else null
    ) {
        Row(Modifier.heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke(); if (leading != null) Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                Text(title, style = VelunaraText.rowTitle)
                subtitle?.let { Text(it, style = VelunaraText.rowSubtitle) }
            }
            if (selected) Box(Modifier.size(28.dp).clip(ExpressiveButtonShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/**
 * Containment surface shapes. They are live getters (not constants): they follow the containment shape
 * style and corner size from Appearance, and recompose callers when those change.
 */
object VelunaraContainmentShapes {
    val Hero: Shape get() = velunaraContainmentShape(32.dp)
    val HeroInner: Shape get() = velunaraContainmentShape(24.dp)
    val Pill: Shape
        get() = com.velunara.browser.ui.theme.layout.VelunaraLayoutState.settings.containmentShapeType.pillShape()
    val Badge: Shape get() = Pill
}

@Composable
fun VelunaraHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = VelunaraContainmentShapes.Hero,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    Card(
        modifier = modifier.fillMaxWidth().liquidGlassChrome(shape, enabled = isGlass, sheenIntensity = sheen),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isGlass || LocalVelunaraSectionHighlighted.current) velunaraGroupSurfaceColor() else containerColor,
            contentColor = if (isGlass) MaterialTheme.colorScheme.onSurface else androidx.compose.material3.contentColorFor(containerColor)
        ),
        border = if (isGlass) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
fun VelunaraActionCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = VelunaraContainmentShapes.HeroInner,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberVelunaraGroupPressScale(source)
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val context = androidx.compose.ui.platform.LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.scale(scale).liquidGlassChrome(shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isGlass || LocalVelunaraSectionHighlighted.current) velunaraGroupSurfaceColor() else containerColor,
            contentColor = if (isGlass) MaterialTheme.colorScheme.onSurface else androidx.compose.material3.contentColorFor(containerColor)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        content = content,
    )
}

@Composable
fun VelunaraStatusHeroCard(
    title: String,
    subtitle: String,
    statusText: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    statusActive: Boolean = true,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    VelunaraHeroCard(modifier = modifier, shape = VelunaraContainmentShapes.Hero, containerColor = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                VelunaraGroupIconBadge(icon, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, size = 46.dp, iconSize = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text(title, style = VelunaraText.cardTitle, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(subtitle, style = VelunaraText.cardBody, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = VelunaraContainmentShapes.Pill,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(ExpressiveButtonShape)
                                .background(if (statusActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        )
                        Text(
                            text = statusText,
                            style = VelunaraText.badge,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                if (actionLabel != null && onActionClick != null) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = onActionClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = VelunaraText.button,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
