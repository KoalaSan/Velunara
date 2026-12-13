package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.velunara.browser.ui.kit.Button
import com.velunara.browser.ui.kit.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.VelunaraText
import androidx.preference.PreferenceManager
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.glass.LocalVelunaraGlassRevision
import com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper

// Visual styling variants for [VelunaraLiquidButton].
enum class VelunaraButtonVariant {
    Filled,
    Tonal,
    Outlined,
    Text,
    Destructive
}

/**
 * Universal interactive liquid-glass button for Velunara.
 *
 * Implements Kyant's AndroidLiquidGlass button model:
 * - Real-time backdrop refraction and progressive blur.
 * - Single specular rim light (eliminates double-outline clashing).
 * - Interactive AGSL touch highlight bloom tracking the user's finger.
 * - Velocity squish and scale spring feedback on press/drag.
 * - Transparent / velunaraGroupSurfaceColor backgrounds so the glass is never masked.
 * - Graceful fallback to Material 3 Expressive buttons when liquid glass is off.
 */
@Composable
fun VelunaraLiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VelunaraButtonVariant = VelunaraButtonVariant.Tonal,
    enabled: Boolean = true,
    shape: Shape = ExpressiveButtonShape,
    pressFx: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    LocalVelunaraGlassRevision.current
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val masterOn = sp.getBoolean("sp_liquid_glass_enabled", false)
    val containmentsOn = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlass = (masterOn || containmentsOn) && (wallpaper?.ready == true || containmentsOn)

    val hapticEngine = remember(context) {
        try { VelunaraHapticEngine.getInstance(context) } catch (_: Exception) { null }
    }

    val handleClick = {
        if (enabled) {
            onClick()
        }
    }

    val cs = MaterialTheme.colorScheme

    val (containerColor, contentColor, tintColor, sheen) = when (variant) {
        VelunaraButtonVariant.Filled -> Quadruple(
            if (isGlass) cs.primaryContainer.copy(alpha = 0.45f) else cs.primary,
            if (isGlass) cs.onPrimaryContainer else cs.onPrimary,
            cs.primaryContainer,
            0.75f
        )
        VelunaraButtonVariant.Tonal -> Quadruple(
            if (isGlass) velunaraGroupSurfaceColor() else cs.surfaceContainerHigh,
            cs.onSurface,
            Color.Unspecified,
            0.55f
        )
        VelunaraButtonVariant.Outlined -> Quadruple(
            if (isGlass) velunaraGroupSurfaceColor() else cs.surfaceContainerHighest,
            cs.onSurface,
            Color.Unspecified,
            0.45f
        )
        VelunaraButtonVariant.Text -> Quadruple(
            Color.Transparent,
            cs.primary,
            Color.Unspecified,
            0.25f
        )
        VelunaraButtonVariant.Destructive -> Quadruple(
            if (isGlass) cs.errorContainer.copy(alpha = 0.40f) else cs.error,
            if (isGlass) cs.onErrorContainer else cs.onError,
            cs.errorContainer,
            0.75f
        )
    }

    if (isGlass && variant != VelunaraButtonVariant.Text) {
        val glassModifier = modifier
            .liquidGlassChrome(
                shape = shape,
                enabled = true,
                sheenIntensity = sheen,
                tintColor = tintColor,
                pressFx = pressFx
            )
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.3f))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = handleClick
            )
            .padding(contentPadding)
            .defaultMinSize(minHeight = 40.dp)

        Row(
            modifier = glassModifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides (if (enabled) contentColor else contentColor.copy(alpha = 0.38f)),
                LocalTextStyle provides VelunaraText.button
            ) {
                content()
            }
        }
    } else {
        // Material 3 fallback path
        when (variant) {
            VelunaraButtonVariant.Filled -> Button(
                onClick = handleClick,
                modifier = modifier.defaultMinSize(minHeight = 40.dp),
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = contentPadding,
                content = content
            )
            VelunaraButtonVariant.Tonal -> FilledTonalButton(
                onClick = handleClick,
                modifier = modifier.defaultMinSize(minHeight = 40.dp),
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = contentPadding,
                content = content
            )
            VelunaraButtonVariant.Outlined -> FilledTonalButton(
                onClick = handleClick,
                modifier = modifier.defaultMinSize(minHeight = 40.dp),
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = contentPadding,
                content = content
            )
            VelunaraButtonVariant.Text -> androidx.compose.material3.TextButton(
                onClick = handleClick,
                modifier = modifier.defaultMinSize(minHeight = 40.dp),
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
                contentPadding = contentPadding,
                content = content
            )
            VelunaraButtonVariant.Destructive -> Button(
                onClick = handleClick,
                modifier = modifier.defaultMinSize(minHeight = 40.dp),
                enabled = enabled,
                shape = shape,
                colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
                contentPadding = contentPadding,
                content = content
            )
        }
    }
}

// Compact circular liquid-glass icon button for toolbars, floating navigation, and quick controls.
@Composable
fun VelunaraLiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 44.dp,
    shape: Shape = ExpressiveButtonShape,
    tint: Color = Color.Unspecified,
    pressFx: Boolean = true,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    LocalVelunaraGlassRevision.current
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val masterOn = sp.getBoolean("sp_liquid_glass_enabled", false)
    val containmentsOn = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val wallpaper = LocalVelunaraGlassWallpaper.current
    val isGlass = (masterOn || containmentsOn) && (wallpaper?.ready == true || containmentsOn)

    val hapticEngine = remember(context) {
        try { VelunaraHapticEngine.getInstance(context) } catch (_: Exception) { null }
    }

    val handleClick = {
        if (enabled) {
            onClick()
        }
    }

    val cs = MaterialTheme.colorScheme
    val effectiveTint = if (tint != Color.Unspecified) tint else cs.onSurface

    if (isGlass) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(velunaraGroupSurfaceColor())
                .liquidGlassChrome(
                    shape = shape,
                    enabled = true,
                    sheenIntensity = 0.50f,
                    pressFx = pressFx
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = handleClick
                )
                .semantics {
                    role = Role.Button
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(
                LocalContentColor provides (if (enabled) effectiveTint else effectiveTint.copy(alpha = 0.38f))
            ) {
                content()
            }
        }
    } else {
        IconButton(
            onClick = handleClick,
            modifier = modifier.size(size),
            enabled = enabled
        ) {
            CompositionLocalProvider(
                LocalContentColor provides (if (enabled) effectiveTint else effectiveTint.copy(alpha = 0.38f))
            ) {
                content()
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
