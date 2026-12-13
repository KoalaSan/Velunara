package com.velunara.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import com.velunara.browser.ui.containment.VelunaraFilterChip
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor

/**
 * ExpressiveQuickActionsPill renders a floating quick-settings bottom pill bar for web toggles
 * with authentic liquid-glass refraction, single-rim chips, and haptic feedback.
 */
@Composable
fun ExpressiveQuickActionsPill(
    isDesktopMode: Boolean,
    isAdBlock: Boolean,
    isDarkMode: Boolean,
    onToggleDesktopMode: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onTranslate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = MaterialTheme.shapes.extraLarge
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_bottom_nav") || isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)

    Surface(
        shape = pillShape,
        color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = if (isGlass) 0.dp else 8.dp,
        tonalElevation = if (isGlass) 0.dp else 3.dp,
        modifier = modifier
            .height(56.dp)
            .then(if (isGlass) Modifier.liquidGlassChrome(pillShape, enabled = true, sheenIntensity = sheen) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            VelunaraFilterChip(
                selected = isDesktopMode,
                onClick = onToggleDesktopMode,
                label = { Text(stringResource(R.string.ui_desktop)) },
                leadingIcon = { Icon(Icons.Rounded.Computer, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )

            VelunaraFilterChip(
                selected = isAdBlock,
                onClick = onToggleAdBlock,
                label = { Text(stringResource(R.string.ui_adblock)) },
                leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )

            VelunaraFilterChip(
                selected = isDarkMode,
                onClick = onToggleDarkMode,
                label = { Text(stringResource(R.string.ui_dark)) },
                leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )

            VelunaraLiquidIconButton(
                onClick = onTranslate,
                size = 36.dp,
                contentDescription = stringResource(R.string.ui_translate)
            ) {
                Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
