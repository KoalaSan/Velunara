package com.velunara.browser.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.components.expressive.sliders.FancySlider
import com.velunara.browser.ui.components.expressive.sliders.HyperOSSlider
import com.velunara.browser.ui.components.expressive.sliders.M2Slider
import com.velunara.browser.ui.components.expressive.sliders.M3Slider
import com.velunara.browser.ui.components.expressive.sliders.fancyThumbShape
import com.velunara.browser.ui.components.expressive.support.LocalSettingsState
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.glass.rememberGlassSheen
import com.velunara.browser.ui.theme.layout.VelunaraSliderType
import com.velunara.browser.ui.theme.layout.pillShape

/**
 * Velunara's slider. Draws the style the user picked ([VelunaraSliderType]) with the real ImageToolbox
 * implementations, live: change the choice and every slider on screen restyles immediately.
 * When Liquid Glass is active every slider is automatically seated in a live glass track.
 *
 * [drawContainer] adds ImageToolbox's own tonal container; leave it off inside Velunara rows/cards,
 * which already provide the containment surface.
 */
@Composable
fun VelunaraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    steps: Int = 0,
    drawContainer: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    typeOverride: VelunaraSliderType? = null,
    glassOverride: Boolean? = null,
) {
    val settings = LocalSettingsState.current
    val isGlass = glassOverride ?: isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sliderType = typeOverride ?: settings.sliderType
    val sheen = rememberGlassSheen(isGlass)
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    val colors: SliderColors = when (sliderType) {
        VelunaraSliderType.FANCY -> SliderDefaults.colors(
            activeTickColor = scheme.inverseSurface,
            inactiveTickColor = scheme.surface,
            activeTrackColor = scheme.primaryContainer,
            inactiveTrackColor = if (isGlass) Color.White.copy(alpha = 0.16f)
            else SwitchDefaults.colors().disabledCheckedTrackColor,
            disabledThumbColor = SliderDefaults.colors().disabledThumbColor,
            disabledActiveTrackColor = SliderDefaults.colors().disabledActiveTrackColor,
            thumbColor = scheme.onPrimaryContainer
        )
        else -> SliderDefaults.colors()
    }

    // Tick haptics for stepped sliders, like ImageToolbox.

    // Ease programmatic changes, but follow the finger exactly while it is down.
    val dragging by interactionSource.collectIsDraggedAsState()
    val pressing by interactionSource.collectIsPressedAsState()
    val eased by animateFloatAsState(value, VelunaraSpring.quick(), label = "sliderValue")
    val shown = if (dragging || pressing) value else eased

    val body: @Composable (Modifier) -> Unit = { mod ->
        when (sliderType) {
            VelunaraSliderType.FANCY -> FancySlider(
                value = shown,
                enabled = enabled,
                colors = colors,
                interactionSource = interactionSource,
                thumbShape = fancyThumbShape(),
                modifier = mod,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                drawContainer = drawContainer
            )
            VelunaraSliderType.MATERIAL_YOU -> M3Slider(
                value = shown,
                enabled = enabled,
                colors = colors,
                interactionSource = interactionSource,
                modifier = mod,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                drawContainer = drawContainer
            )
            VelunaraSliderType.MATERIAL -> M2Slider(
                value = shown,
                enabled = enabled,
                colors = colors,
                interactionSource = interactionSource,
                modifier = mod,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                drawContainer = drawContainer
            )
            VelunaraSliderType.HYPEROS -> HyperOSSlider(
                value = shown,
                enabled = enabled,
                colors = colors,
                interactionSource = interactionSource,
                modifier = mod,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps,
                drawContainer = drawContainer
            )
        }
    }

    if (isGlass) {
        val shape = settings.shapeType.pillShape()
        Box(
            modifier = modifier.liquidGlassChrome(
                shape = shape,
                enabled = true,
                sheenIntensity = sheen * 0.75f,
                pressFx = false
            )
        ) {
            body(Modifier.padding(horizontal = 4.dp))
        }
    } else {
        body(modifier)
    }
}
