package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.components.VelunaraSpring

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Waves
import com.velunara.browser.ui.kit.Button
import androidx.compose.material3.ButtonDefaults
import com.velunara.browser.ui.kit.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.components.EnhancedSliderItem
import com.velunara.browser.ui.components.VelunaraSlider
import com.velunara.browser.ui.components.VelunaraSwitch
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.VelunaraGroupRow
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.VelunaraSettingsToggleRow
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupPositionFor
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.containment.rememberVelunaraGroupPressScale
import com.velunara.browser.ui.containment.rememberVelunaraGroupShape
import com.velunara.browser.ui.glass.rememberGlassSheen
import com.velunara.browser.ui.icons.imagetoolbox.Android
import com.velunara.browser.ui.icons.imagetoolbox.Animation
import com.velunara.browser.ui.icons.imagetoolbox.AutoAwesome
import com.velunara.browser.ui.icons.imagetoolbox.Cube
import com.velunara.browser.ui.icons.imagetoolbox.HyperOS
import com.velunara.browser.ui.icons.imagetoolbox.IOS
import com.velunara.browser.ui.icons.imagetoolbox.ImageToolboxIcons
import com.velunara.browser.ui.icons.imagetoolbox.MaterialDesign
import com.velunara.browser.ui.icons.imagetoolbox.MiniEdit
import com.velunara.browser.ui.icons.imagetoolbox.Percent
import com.velunara.browser.ui.icons.imagetoolbox.RadioButtonChecked
import com.velunara.browser.ui.icons.imagetoolbox.RadioButtonUnchecked
import com.velunara.browser.ui.icons.imagetoolbox.RoundedCorner
import com.velunara.browser.ui.icons.imagetoolbox.SamsungLetter
import com.velunara.browser.ui.icons.imagetoolbox.Slider
import com.velunara.browser.ui.icons.imagetoolbox.Timelapse
import com.velunara.browser.ui.icons.imagetoolbox.ToggleOff
import com.velunara.browser.ui.icons.imagetoolbox.ToggleOn
import com.velunara.browser.ui.icons.imagetoolbox.Windows
import com.velunara.browser.ui.theme.layout.VelunaraBadgeShape
import com.velunara.browser.ui.theme.layout.VelunaraContainmentShapeChoice
import com.velunara.browser.ui.theme.layout.VelunaraFlingType
import com.velunara.browser.ui.theme.layout.VelunaraPullRefreshStyle
import com.velunara.browser.ui.components.pullrefresh.PullRefreshStylePreview
import com.velunara.browser.ui.theme.layout.VelunaraLayoutState
import com.velunara.browser.ui.theme.layout.VelunaraShapeType
import com.velunara.browser.ui.theme.layout.VelunaraSliderType
import com.velunara.browser.ui.theme.layout.VelunaraSwitchType
import com.velunara.browser.ui.theme.layout.cornerShape
import com.velunara.browser.ui.theme.layout.velunaraFlingBehavior
import com.velunara.browser.ui.theme.layout.rememberVelunaraLayoutSettings
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.material3.Icon

/**
 * Expressive Layout & Controls (ImageToolbox-style).
 *
 * Everything here is live: picking a switch / slider / shape / fling style, or moving a slider,
 * restyles the whole app on the spot - the picker sheets stay open so you can try each option and
 * see it applied behind the sheet. Liquid Glass needs no switch type: while it is active every
 * switch automatically becomes the glass toggle.
 */
@Composable
fun VelunaraLayoutSettingsSection(
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = rememberVelunaraLayoutSettings()
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")

    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val total = 7
    fun pos(i: Int) = velunaraGroupPositionFor(i, total)

    VelunaraSettingsSection(
        title = "Expressive Layout & Controls",
        icon = Icons.Rounded.Gesture,
        cardId = "appearance_layout_controls",
        targetHighlightId = targetHighlightItemId,
        modifier = modifier
    ) {
        Text(
            text = "Switch, slider and shape styles from ImageToolbox - changes apply instantly across Velunara.",
            style = VelunaraText.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        VelunaraGroupRow(
            icon = ImageToolboxIcons.Rounded.ToggleOn,
            title = "Switch Type",
            subtitle = if (isGlass) "Liquid Glass toggle (automatic while glass is on)" else settings.switchType.title,
            position = pos(0),
            iconContainer = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_SWITCH }
        )
        VelunaraGroupRow(
            icon = ImageToolboxIcons.Rounded.Slider,
            title = "Slider Type",
            subtitle = settings.sliderType.title,
            position = pos(1),
            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_SLIDER }
        )
        VelunaraGroupRow(
            icon = ImageToolboxIcons.Rounded.RoundedCorner,
            title = "Shapes Type",
            subtitle = settings.shapeType.title,
            position = pos(2),
            iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_SHAPE }
        )

        EnhancedSliderItem(
            value = settings.cornersSize,
            title = "Corners Size",
            icon = ImageToolboxIcons.Rounded.Percent,
            valueText = String.format(Locale.US, "%.2f", settings.cornersSize),
            defaultValue = 1f,
            valueRange = 0f..2f,
            position = pos(3),
            onValueChange = { v -> VelunaraLayoutState.update(context) { it.copy(cornersSize = v) } }
        )

        VelunaraGroupRow(
            icon = ImageToolboxIcons.Rounded.Animation,
            title = "Fling Type",
            subtitle = "${settings.flingType.title} · Applies to lists & app surfaces",
            position = pos(4),
            iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_FLING }
        )

        VelunaraGroupRow(
            icon = Icons.Rounded.Refresh,
            title = "Pull to Refresh",
            subtitle = "${settings.pullRefreshStyle.title} · Pull-down indicator style",
            position = pos(5),
            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_PULL_REFRESH }
        )

        EnhancedSliderItem(
            value = settings.motionDurationScale,
            title = "Motion Duration Scale",
            icon = Icons.Rounded.FastForward,
            valueText = String.format(Locale.US, "%.2fx", settings.motionDurationScale),
            defaultValue = 1f,
            valueRange = 0.25f..3f,
            steps = 10,
            position = pos(6),
            onValueChange = { v -> VelunaraLayoutState.update(context) { it.copy(motionDurationScale = v) } }
        )
    }

    // Containment shapes  containment's own shape style, corner size and icon container shape.
    val totalContainment = 4
    fun cpos(i: Int) = velunaraGroupPositionFor(i, totalContainment)

    VelunaraSettingsSection(
        title = "Containment Shapes",
        icon = Icons.Rounded.Category,
        cardId = "appearance_containment_shapes",
        targetHighlightId = targetHighlightItemId,
        modifier = modifier
    ) {
        Text(
            text = "Shape of Velunara's cards, rows, chips and icon containers. Follows Shapes Type unless you pick your own.",
            style = VelunaraText.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        VelunaraGroupRow(
            icon = ImageToolboxIcons.Rounded.RoundedCorner,
            title = "Containment Shape",
            subtitle = if (settings.containmentShape == VelunaraContainmentShapeChoice.FOLLOW_APP)
                "Following Shapes Type · ${settings.shapeType.title}" else settings.containmentShape.title,
            position = cpos(0),
            iconContainer = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_CONTAIN_SHAPE }
        )
        VelunaraSettingsToggleRow(
            title = "Own Corner Size",
            subtitle = if (settings.containmentOwnCorners) "Containment uses its own corner size" else "Containment follows Corners Size",
            icon = ImageToolboxIcons.Rounded.Percent,
            checked = settings.containmentOwnCorners,
            position = cpos(1),
            onCheckedChange = { v -> VelunaraLayoutState.update(context) { it.copy(containmentOwnCorners = v) } }
        )
        EnhancedSliderItem(
            value = settings.containmentCornersSize,
            title = "Containment Corners",
            icon = ImageToolboxIcons.Rounded.RoundedCorner,
            valueText = String.format(Locale.US, "%.2f", settings.containmentCornersSize),
            defaultValue = 1f,
            valueRange = 0f..2f,
            position = cpos(2),
            enabled = settings.containmentOwnCorners,
            onValueChange = { v -> VelunaraLayoutState.update(context) { it.copy(containmentCornersSize = v) } }
        )
        VelunaraGroupRow(
            icon = Icons.Rounded.Category,
            title = "Icon Container Shape",
            subtitle = settings.badgeShape.title,
            position = cpos(3),
            iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            trailing = { EditGlyph() },
            onClick = { sheet = SHEET_BADGE_SHAPE }
        )
    }

    // Pickers  selection applies immediately; the sheet stays open to compare styles.

    if (sheet == SHEET_SWITCH) {
        ChoiceSheet(
            title = "Switch Type",
            headerIcon = ImageToolboxIcons.Rounded.ToggleOff,
            items = VelunaraSwitchType.entries,
            selected = settings.switchType,
            banner = if (isGlass) "Liquid Glass is on, so every switch is the glass toggle automatically. " +
                "Your choice below applies as soon as Liquid Glass is off." else null,
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(switchType = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            val demo = rememberDemoToggle()
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = item.icon(),
                position = position,
                onClick = onClick,
                trailingPreview = {
                    // Always shows the real style (glassOverride = false) even while glass is active.
                    VelunaraSwitch(
                        checked = demo.value,
                        onCheckedChange = { demo.value = it },
                        thumbIcon = Icons.Rounded.Info,
                        typeOverride = item,
                        glassOverride = false
                    )
                }
            )
        }
    }

    if (sheet == SHEET_SLIDER) {
        ChoiceSheet(
            title = "Slider Type",
            headerIcon = ImageToolboxIcons.Rounded.Slider,
            items = VelunaraSliderType.entries,
            selected = settings.sliderType,
            banner = null,
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(sliderType = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = item.icon(),
                position = position,
                onClick = onClick,
                bottomPreview = { SliderDemo(item) }
            )
        }
    }

    if (sheet == SHEET_SHAPE) {
        ChoiceSheet(
            title = "Shapes Type",
            headerIcon = ImageToolboxIcons.Rounded.RoundedCorner,
            items = VelunaraShapeType.entries,
            selected = settings.shapeType,
            banner = null,
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(shapeType = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = ImageToolboxIcons.Rounded.RoundedCorner,
                position = position,
                onClick = onClick,
                trailingPreview = {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(item.cornerShape(16.dp, multiplier = settings.cornersSize.coerceAtLeast(0.4f)))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            )
                    )
                }
            )
        }
    }

    if (sheet == SHEET_CONTAIN_SHAPE) {
        ChoiceSheet(
            title = "Containment Shape",
            headerIcon = ImageToolboxIcons.Rounded.RoundedCorner,
            items = VelunaraContainmentShapeChoice.entries,
            selected = settings.containmentShape,
            banner = null,
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(containmentShape = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            val previewType = item.type ?: settings.shapeType
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = ImageToolboxIcons.Rounded.RoundedCorner,
                position = position,
                onClick = onClick,
                trailingPreview = {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(previewType.cornerShape(16.dp, multiplier = VelunaraLayoutState.containmentCorners.coerceAtLeast(0.4f)))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            )
                    )
                }
            )
        }
    }

    if (sheet == SHEET_BADGE_SHAPE) {
        ChoiceSheet(
            title = "Icon Container Shape",
            headerIcon = Icons.Rounded.Category,
            items = VelunaraBadgeShape.entries,
            selected = settings.badgeShape,
            banner = "Mixed gives each icon its own Material 3 Expressive shape, like the Expressive Keyboard. Pick one shape to use it everywhere.",
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(badgeShape = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = Icons.Rounded.Category,
                position = position,
                onClick = onClick,
                trailingPreview = {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(item.shape(settings.containmentShapeType, VelunaraLayoutState.containmentCorners))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Star, null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        }
    }

    if (sheet == SHEET_FLING) {
        ChoiceSheet(
            title = "Fling Type",
            headerIcon = ImageToolboxIcons.Rounded.Animation,
            items = VelunaraFlingType.entries,
            selected = settings.flingType,
            banner = null,
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(flingType = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = item.icon(),
                position = position,
                onClick = onClick,
                trailingPreview = { FlingDemo(item) }
            )
        }
    }

    if (sheet == SHEET_PULL_REFRESH) {
        ChoiceSheet(
            title = "Pull to Refresh",
            headerIcon = Icons.Rounded.Refresh,
            items = VelunaraPullRefreshStyle.entries,
            selected = settings.pullRefreshStyle,
            banner = "Each preview loops a simulated pull and is the same indicator the browser draws - " +
                "drag on a preview to scrub it yourself. Only the look changes; the gesture is Firefox's.",
            onSelect = { t -> VelunaraLayoutState.update(context) { it.copy(pullRefreshStyle = t) } },
            onDismiss = { sheet = null }
        ) { item, selected, position, onClick ->
            ChoiceCard(
                selected = selected,
                title = item.title,
                subtitle = item.subtitle,
                icon = item.icon(),
                position = position,
                onClick = onClick,
                bottomPreview = { PullRefreshStylePreview(item) }
            )
        }
    }
}

private const val SHEET_SWITCH = "switch"
private const val SHEET_SLIDER = "slider"
private const val SHEET_SHAPE = "shape"
private const val SHEET_FLING = "fling"
private const val SHEET_PULL_REFRESH = "pull_refresh"
private const val SHEET_CONTAIN_SHAPE = "containment_shape"
private const val SHEET_BADGE_SHAPE = "badge_shape"

// Icons (ImageToolbox)

private fun VelunaraSwitchType.icon(): ImageVector = when (this) {
    VelunaraSwitchType.MATERIAL_YOU -> ImageToolboxIcons.Rounded.MaterialDesign
    VelunaraSwitchType.COMPOSE -> ImageToolboxIcons.Rounded.Cube
    VelunaraSwitchType.PIXEL -> ImageToolboxIcons.Rounded.Android
    VelunaraSwitchType.FLUENT -> ImageToolboxIcons.Rounded.Windows
    VelunaraSwitchType.CUPERTINO -> ImageToolboxIcons.Rounded.IOS
    VelunaraSwitchType.HYPEROS -> ImageToolboxIcons.Rounded.HyperOS
    VelunaraSwitchType.ONE_UI -> ImageToolboxIcons.Rounded.SamsungLetter
}

private fun VelunaraSliderType.icon(): ImageVector = when (this) {
    VelunaraSliderType.FANCY -> ImageToolboxIcons.Rounded.AutoAwesome
    VelunaraSliderType.MATERIAL_YOU -> ImageToolboxIcons.Rounded.MaterialDesign
    VelunaraSliderType.MATERIAL -> ImageToolboxIcons.Rounded.Android
    VelunaraSliderType.HYPEROS -> ImageToolboxIcons.Rounded.HyperOS
}

private fun VelunaraPullRefreshStyle.icon(): ImageVector = when (this) {
    VelunaraPullRefreshStyle.CURRENT -> Icons.Rounded.Refresh
    VelunaraPullRefreshStyle.OVERCAST_MORPH -> Icons.Rounded.Category
    VelunaraPullRefreshStyle.FIREFOX -> Icons.Rounded.Language
    VelunaraPullRefreshStyle.WAVY_ARC -> Icons.Rounded.Waves
    VelunaraPullRefreshStyle.MORPH_LADDER -> ImageToolboxIcons.Rounded.AutoAwesome
    VelunaraPullRefreshStyle.LIQUID_BRIDGE -> Icons.Rounded.WaterDrop
}

private fun VelunaraFlingType.icon(): ImageVector = when (this) {
    VelunaraFlingType.DEFAULT -> ImageToolboxIcons.Rounded.Android
    VelunaraFlingType.SMOOTH -> Icons.Rounded.Waves
    VelunaraFlingType.IOS_STYLE -> ImageToolboxIcons.Rounded.IOS
    VelunaraFlingType.SNAPPY -> Icons.Rounded.Bolt
    VelunaraFlingType.FLOATY -> Icons.Rounded.Air
    VelunaraFlingType.REDUCED_MOTION -> Icons.Rounded.Block
}

@Composable
private fun EditGlyph() {
    Icon(
        imageVector = ImageToolboxIcons.Rounded.MiniEdit,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

// Picker sheet

@Composable
private fun <T> ChoiceSheet(
    title: String,
    headerIcon: ImageVector,
    items: List<T>,
    selected: T,
    banner: String?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    row: @Composable (item: T, selected: Boolean, position: VelunaraGroupPosition, onClick: () -> Unit) -> Unit,
) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.6f).dp
    VelunaraSheet(
        onDismissRequest = onDismiss,
        titleContent = { SheetTitle(title, headerIcon) },
        actionContent = { CloseButton(onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState(), flingBehavior = velunaraFlingBehavior())
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (banner != null) {
                Text(
                    text = banner,
                    style = VelunaraText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            items.forEachIndexed { index, item ->
                row(item, item == selected, velunaraGroupPositionFor(index, items.size)) { onSelect(item) }
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .clip(ExpressiveButtonShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = VelunaraText.dialogTitle,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RowScope.CloseButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
    ) {
        Text("Close", fontWeight = FontWeight.SemiBold)
    }
}

// One selectable option: Velunara containment surface, live glass, spring press, animated selection.
@Composable
private fun ChoiceCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: ImageVector,
    position: VelunaraGroupPosition,
    onClick: () -> Unit,
    trailingPreview: (@Composable () -> Unit)? = null,
    bottomPreview: (@Composable () -> Unit)? = null,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheen = rememberGlassSheen(isGlass)
    val scheme = MaterialTheme.colorScheme
    val shape = rememberVelunaraGroupShape(position)
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressScale = rememberVelunaraGroupPressScale(source)
    val surface = velunaraGroupSurfaceColor()

    val container by animateColorAsState(
        targetValue = if (selected) scheme.secondaryContainer.copy(alpha = if (isGlass) 0.55f else 1f) else surface,
        animationSpec = VelunaraSpring.calm(),
        label = "choiceContainer"
    )
    val outline by animateColorAsState(
        targetValue = if (selected) scheme.onSecondaryContainer.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = VelunaraSpring.calm(),
        label = "choiceOutline"
    )

    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        interactionSource = source,
        modifier = Modifier
            .fillMaxWidth()
            .scale(pressScale)
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen, pressFx = true)
            .then(if (selected) Modifier.border(1.5.dp, outline, shape) else Modifier), glass = false
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VelunaraGroupIconBadge(
                    icon = icon,
                    container = if (selected) scheme.primary else scheme.secondaryContainer,
                    tint = if (selected) scheme.onPrimary else scheme.onSecondaryContainer,
                    size = 40.dp,
                    iconSize = 22.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = VelunaraText.rowTitle,
                        color = scheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = VelunaraText.rowSubtitle,
                        color = scheme.onSurfaceVariant
                    )
                }
                if (trailingPreview != null) {
                    Spacer(Modifier.width(10.dp))
                    trailingPreview()
                }
                Spacer(Modifier.width(8.dp))
                Crossfade(targetState = selected, animationSpec = VelunaraSpring.quick(), label = "choiceRadio") { on ->
                    Icon(
                        imageVector = if (on) ImageToolboxIcons.Rounded.RadioButtonChecked
                        else ImageToolboxIcons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (on) "Selected" else "Not selected",
                        tint = if (on) scheme.primary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            if (bottomPreview != null) {
                Spacer(Modifier.height(8.dp))
                bottomPreview()
            }
        }
    }
}

// Live previews

// Flips by itself so each switch style shows its animation; any tap on it also flips it.
@Composable
private fun rememberDemoToggle(): androidx.compose.runtime.MutableState<Boolean> {
    val state = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1900)
            state.value = !state.value
        }
    }
    return state
}

@Composable
private fun SliderDemo(type: VelunaraSliderType) {
    val animActive = com.velunara.browser.ui.components.rememberAnimationActive()
    val transition = rememberInfiniteTransition(label = "sliderDemo")
    val auto by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "sliderDemoValue"
    )
    var user by remember { mutableStateOf<Float?>(null) }
    VelunaraSlider(
        value = user ?: (if (animActive) auto else 0.5f),
        onValueChange = { user = it },
        valueRange = 0f..1f,
        typeOverride = type,
        glassOverride = false,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun FlingDemo(type: VelunaraFlingType) {
    val (duration, overshoot) = when (type) {
        VelunaraFlingType.DEFAULT -> 900 to false
        VelunaraFlingType.SMOOTH -> 1150 to false
        VelunaraFlingType.IOS_STYLE -> 1300 to true
        VelunaraFlingType.SNAPPY -> 520 to false
        VelunaraFlingType.FLOATY -> 1700 to false
        VelunaraFlingType.REDUCED_MOTION -> 140 to false
    }
    val decel = CubicBezierEasing(0.1f, 0.9f, 0.2f, 1f)
    val animActive = com.velunara.browser.ui.components.rememberAnimationActive()
    val transition = rememberInfiniteTransition(label = "flingDemo")
    val animatedX by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = duration + 800
                0f at 0
                if (overshoot) 1.12f at (duration * 0.65f).toInt() using decel
                1f at duration using decel
                1f at duration + 800
            }
        ),
        label = "flingDemoX"
    )
    val x = if (animActive) animatedX else 0.5f
    val track = 52.dp
    val dot = 12.dp
    Box(modifier = Modifier.size(width = track, height = dot)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(width = track, height = 4.dp)
                .clip(ExpressiveButtonShape)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Box(
            Modifier
                .offset(x = (track - dot) * x.coerceIn(0f, 1.2f))
                .size(dot)
                .clip(ExpressiveButtonShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}
