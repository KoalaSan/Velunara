package com.velunara.browser.ui.containment

import com.velunara.browser.ui.components.VelunaraSpring

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import com.velunara.browser.ui.theme.VelunaraText

/*
 * PixelMusic-style sheet building blocks for Velunara.
 *
 * Use inside VelunaraSheet { } to get the same language as PixelMusic's song-options sheet:
 *  - a header with a rounded 80dp leading visual and a light, large title
 *  - fully rounded (pill) action buttons with tonal color roles, min height 66dp
 *  - circular icon actions that sit beside a wide pill
 *  - a segmented pill switcher pinned to the bottom of the sheet
 */


private const val SHEET_GLASS_KEY = "sp_liquid_glass_containments"

/**
 * Surface used by every sheet part. With liquid glass on it is a live refracting glass chip tinted
 * with [tint] (the sheet already paints the shared wallpaper backdrop behind it); otherwise a flat
 * filled container. Tappable parts pass [onClick] and get Kyant-style press feedback on glass.
 */
@Composable
fun Modifier.velunaraSheetSurface(
    shape: Shape,
    color: Color,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Button,
    sheen: Float = 0.45f,
): Modifier {
    val glass = isLiquidGlassEnabled(SHEET_GLASS_KEY)
    val base = this.clip(shape)
    val styled = if (glass) {
        base.liquidGlassChrome(shape = shape, enabled = true, sheenIntensity = sheen, tintColor = color, pressFx = onClick != null)
    } else {
        base.background(color)
    }
    return if (onClick != null) styled.clickable(role = role, onClick = onClick) else styled
}

// Rounded card container for grouped content (pickers, info rows, lists).
@Composable
fun VelunaraSheetCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .velunaraSheetSurface(shape, color, onClick, sheen = 0.3f)
            .padding(contentPadding),
        content = content,
    )
}

// Small uppercase-free section label used above groups of actions.
@Composable
fun VelunaraSheetSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = VelunaraText.sectionHeader,
        modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

/**
 * Full-width list action: leading icon in a round chip, title + optional subtitle, optional trailing.
 * For lists of actions that are too many/too long for pill pairs (menus, per-item options).
 */
@Composable
fun VelunaraSheetListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: VelunaraSheetTone = VelunaraSheetTone.Secondary,
    selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
    val danger = tone == VelunaraSheetTone.Danger
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .velunaraSheetSurface(RoundedCornerShape(32.dp), container, onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(44.dp)
                    .velunaraSheetSurface(CircleShape, tone.container()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tone.content(), modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(16.dp))
        } else Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
                text = title,
                style = VelunaraText.rowTitle,
                color = if (danger) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = VelunaraText.rowSubtitle,
                )
            }
        }
        trailing?.let { Spacer(Modifier.width(8.dp)); it() }
    }
}

// Colour roles for [VelunaraSheetPill] / [VelunaraSheetIconPill].
enum class VelunaraSheetTone { Primary, Secondary, Tertiary, TertiaryStrong, Neutral, Danger }

@Composable
private fun VelunaraSheetTone.container(): Color = when (this) {
    VelunaraSheetTone.Primary -> MaterialTheme.colorScheme.primaryContainer
    VelunaraSheetTone.Secondary -> MaterialTheme.colorScheme.secondaryContainer
    VelunaraSheetTone.Tertiary -> MaterialTheme.colorScheme.tertiaryContainer
    VelunaraSheetTone.TertiaryStrong -> MaterialTheme.colorScheme.tertiary
    VelunaraSheetTone.Neutral -> MaterialTheme.colorScheme.surfaceVariant
    VelunaraSheetTone.Danger -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun VelunaraSheetTone.content(): Color = when (this) {
    VelunaraSheetTone.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
    VelunaraSheetTone.Secondary -> MaterialTheme.colorScheme.onSecondaryContainer
    VelunaraSheetTone.Tertiary -> MaterialTheme.colorScheme.onTertiaryContainer
    VelunaraSheetTone.TertiaryStrong -> MaterialTheme.colorScheme.onTertiary
    VelunaraSheetTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    VelunaraSheetTone.Danger -> MaterialTheme.colorScheme.onErrorContainer
}

// Wide pill action: icon + label, 66dp tall, fully rounded. Live glass when liquid glass is on.
@Composable
fun VelunaraSheetPill(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: VelunaraSheetTone = VelunaraSheetTone.Secondary,
    minHeight: Dp = 66.dp,
) {
    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .velunaraSheetSurface(CircleShape, tone.container(), onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content(), modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = VelunaraText.button,
            color = tone.content(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Circular icon action that sits next to a wide pill (favourite / share style).
@Composable
fun VelunaraSheetIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tone: VelunaraSheetTone = VelunaraSheetTone.Neutral,
    minHeight: Dp = 66.dp,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else tone.container(),
        animationSpec = VelunaraSpring.calm(), label = "sheet_icon_pill_container"
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else tone.content(),
        animationSpec = VelunaraSpring.calm(), label = "sheet_icon_pill_content"
    )
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .velunaraSheetSurface(CircleShape, container, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(if (minHeight < 56.dp) 22.dp else 28.dp))
    }
}

// Sheet header: rounded 80dp visual, light large title, optional subtitle and trailing action.
@Composable
fun VelunaraSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            // Filenames, hosts and URLs are unbroken strings: the big wide headline tier wrapped them
            // mid-word over many lines. They get the compact normal-width tier, a hard line cap and a
            // middle ellipsis that keeps the extension; ordinary titles keep the large headline.
            val unbroken = ' ' !in title.trim()
            val compactTitle = unbroken && title.length > 14
            Text(
                text = if (unbroken && title.length > 36) {
                    com.velunara.browser.ui.components.formatMiddleEllipsisFileName(title, 36)
                } else title,
                style = if (compactTitle) VelunaraText.sheetTitleCompact else VelunaraText.sheetTitle,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = if ("://" in subtitle) VelunaraText.urlText else VelunaraText.rowSubtitle,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

// One segment of [VelunaraSheetSegmentedBar].
data class VelunaraSheetSegment(val label: String, val icon: ImageVector)

/**
 * Bottom pill switcher (OPTIONS | INFO in PixelMusic). The selected segment is filled with
 * primaryContainer, the others sit on a darker surface inside a surfaceContainerHigh track.
 */
@Composable
fun VelunaraSheetSegmentedBar(
    segments: List<VelunaraSheetSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .velunaraSheetSurface(CircleShape, MaterialTheme.colorScheme.surfaceContainerHighest, sheen = 0.3f)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        segments.forEachIndexed { index, segment ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                VelunaraSpring.calm(), label = "segment_bg"
            )
            val fg by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                VelunaraSpring.calm(), label = "segment_fg"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .velunaraSheetSurface(CircleShape, bg, { onSelect(index) }, role = Role.Tab, sheen = if (selected) 0.5f else 0.15f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(segment.icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = segment.label.uppercase(),
                    style = VelunaraText.tabLabel,
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

// Convenience row that lays pills out with the 10dp rhythm used in PixelMusic.
@Composable
fun VelunaraSheetActionRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// Cookie-shaped check badge shown on a selected [VelunaraSheetChoicePill] / row.
@Composable
fun VelunaraSheetCheckBadge(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, checkColor: Color = MaterialTheme.colorScheme.onPrimary) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(com.velunara.browser.ui.theme.ExpressiveButtonShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = checkColor, modifier = Modifier.size(16.dp))
    }
}

/**
 * Selectable choice for a pair/trio of options (view mode, layout...). Icon above a (max 2 line) label so
 * long names never get chopped mid-word, fully rounded, with a cookie check badge when [selected].
 * Selected = primaryContainer, unselected = tonal [VelunaraSheetTone.Neutral] on glass/filled surface.
 */
@Composable
fun VelunaraSheetChoicePill(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 88.dp,
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = VelunaraSpring.calm(), label = "sheet_choice_container"
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = VelunaraSpring.calm(), label = "sheet_choice_content"
    )
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .velunaraSheetSurface(RoundedCornerShape(40.dp), container, onClick, role = Role.RadioButton)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(26.dp))
            Text(
                text = text,
                style = VelunaraText.chip,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = content,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        if (selected) VelunaraSheetCheckBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

/**
 * Full-width row with a round icon chip, title/subtitle and a switch. The whole row toggles. The switch
 * is the shared [com.velunara.browser.ui.components.IconSwitch], so it follows the chosen switch style and
 * becomes the liquid glass toggle while Liquid Glass is on.
 */
@Composable
fun VelunaraSheetToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchIcon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: VelunaraSheetTone = VelunaraSheetTone.Secondary,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .velunaraSheetSurface(RoundedCornerShape(36.dp), MaterialTheme.colorScheme.surfaceContainerHighest, { onCheckedChange(!checked) }, role = Role.Switch)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(48.dp).velunaraSheetSurface(CircleShape, tone.container()), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tone.content(), modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
        } else Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f).padding(end = 6.dp)) {
            Text(title, style = VelunaraText.rowTitle)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = VelunaraText.rowSubtitle)
            }
        }
        Spacer(Modifier.width(10.dp))
        com.velunara.browser.ui.components.IconSwitch(checked = checked, icon = switchIcon, onCheckedChange = onCheckedChange)
    }
}
