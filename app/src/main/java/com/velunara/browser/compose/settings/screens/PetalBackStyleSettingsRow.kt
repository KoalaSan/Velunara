package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.components.VelunaraSpring

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import com.velunara.browser.ui.kit.Card
import androidx.compose.material3.CardDefaults
import com.velunara.browser.ui.kit.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.predictive.VelunaraBackExitDirection
import com.velunara.browser.predictive.VelunaraBackStyle
import com.velunara.browser.predictive.VelunaraBackStylePreview
import com.velunara.browser.ui.components.VelunaraSlider
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupShape
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.theme.VelunaraText
import kotlin.math.roundToInt

@Composable
private fun VelunaraBackStyle.label(): String = stringResource(
    when (this) {
        VelunaraBackStyle.Velunara -> R.string.ui_back_style_velunara
        VelunaraBackStyle.Aosp -> R.string.ui_back_style_aosp
        VelunaraBackStyle.Slide -> R.string.ui_back_style_slide
        VelunaraBackStyle.Scale -> R.string.ui_back_style_scale
        VelunaraBackStyle.Classic -> R.string.ui_back_style_classic
    }
)

/**
 * Shown under the "Predictive Back Animations" switch while it is on. Moving the slider (or
 * tapping a label) switches the style immediately; the preview loops that style's gesture with
 * the depth-blur setting applied, so the combination is visible before you leave the screen.
 */
@Composable
fun VelunaraBackStyleSettingsRow(
    position: VelunaraGroupPosition,
    style: VelunaraBackStyle,
    exitDirection: VelunaraBackExitDirection,
    depthBlur: Boolean,
    onStyleChange: (VelunaraBackStyle) -> Unit,
    onExitDirectionChange: (VelunaraBackExitDirection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val shape = velunaraGroupShape(position)

    // Local copy so the thumb and preview react on the very frame the finger moves.
    var sliderValue by remember { mutableFloatStateOf(style.index.toFloat()) }
    LaunchedEffect(style) { sliderValue = style.index.toFloat() }
    val shownStyle = VelunaraBackStyle.fromIndex(sliderValue.roundToInt())

    fun choose(target: VelunaraBackStyle) {
        if (target == shownStyle) return
        sliderValue = target.index.toFloat()
        onStyleChange(target)
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = velunaraGroupSurfaceColor()),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen), glass = false
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VelunaraGroupIconBadge(
                    Icons.Rounded.Animation,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.ui_back_style_title),
                        style = VelunaraText.rowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(R.string.ui_back_style_subtitle),
                        style = VelunaraText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                VelunaraBackStylePreview(
                    style = shownStyle,
                    blurEnabled = depthBlur,
                    exitDirection = exitDirection,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        shownStyle.label(),
                        style = VelunaraText.pageTitle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(
                            if (depthBlur) R.string.ui_back_style_blur_on else R.string.ui_back_style_blur_off
                        ),
                        style = VelunaraText.cardBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            VelunaraSlider(
                value = sliderValue,
                onValueChange = { raw ->
                    sliderValue = raw
                    choose(VelunaraBackStyle.fromIndex(raw.roundToInt()))
                },
                valueRange = 0f..(VelunaraBackStyle.entries.size - 1).toFloat(),
                steps = VelunaraBackStyle.entries.size - 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(Modifier.fillMaxWidth()) {
                VelunaraBackStyle.entries.forEach { entry ->
                    val selected = entry == shownStyle
                    Text(
                        text = entry.label(),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { choose(entry) }
                            .padding(vertical = 4.dp),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        style = VelunaraText.tabLabel.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(
                visible = shownStyle == VelunaraBackStyle.Scale,
                enter = expandVertically(animationSpec = VelunaraSpring.calm()) + fadeIn(animationSpec = VelunaraSpring.calm()),
                exit = shrinkVertically(animationSpec = VelunaraSpring.calm()) + fadeOut(animationSpec = VelunaraSpring.calm()),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.ui_back_exit_direction),
                        style = VelunaraText.sectionHeader,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    com.velunara.browser.ui.components.ExpressiveButtonGroup(
                        items = VelunaraBackExitDirection.entries.map { direction ->
                            com.velunara.browser.ui.components.ExpressiveSegmentItem(
                                id = direction.name,
                                label = stringResource(
                                    when (direction) {
                                        VelunaraBackExitDirection.FollowGesture -> R.string.ui_back_exit_follow
                                        VelunaraBackExitDirection.AlwaysRight -> R.string.ui_back_exit_right
                                        VelunaraBackExitDirection.AlwaysLeft -> R.string.ui_back_exit_left
                                    }
                                )
                            )
                        },
                        selectedId = exitDirection.name,
                        onItemSelected = { id ->
                            VelunaraBackExitDirection.entries.firstOrNull { it.name == id }?.let(onExitDirectionChange)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
