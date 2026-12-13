package com.velunara.browser.account.progress

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.theme.VelunaraText
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.preference.PreferenceManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog
import com.velunara.browser.ui.components.VelunaraLiquidButton
import com.velunara.browser.ui.components.VelunaraButtonVariant
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velunara.browser.R
import com.velunara.browser.account.VelunaraUserProfile
import com.velunara.browser.account.ProfileAvatarDisplay
import com.velunara.browser.ui.components.bouncyClickable
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.theme.MaterialShapes
import com.velunara.browser.ui.theme.toShape
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

private fun badgeIcon(id: String): ImageVector = when (id) {
    "first_steps", "tab_juggler", "tab_titan" -> Icons.Rounded.Tab
    "collector", "librarian" -> Icons.Rounded.Bookmark
    "downloader", "hoarder" -> Icons.Rounded.Download
    "shield_up", "fortress" -> Icons.Rounded.Shield
    "regular", "loyal" -> Icons.Rounded.CalendarMonth
    "supporter", "patron" -> Icons.Rounded.Favorite
    else -> Icons.Rounded.EmojiEvents
}

private fun fmt(n: Long): String = NumberFormat.getIntegerInstance().format(n)

@Composable
fun VelunaraProfileCard(
    profile: VelunaraUserProfile,
    onAvatarClick: () -> Unit,
    onEditName: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { VelunaraProgressStore.init(ctx) }
    val xp = VelunaraProgressStore.xp
    val level = VelunaraXp.level(xp)
    val progress by animateFloatAsState(VelunaraXp.progress(xp), MaterialTheme.motionScheme.slowEffectsSpec(), label = "xpBar")
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(36.dp)
    val glass = isLiquidGlassEnabled()
    val showcased = VELUNARA_BADGES.filter { it.id in VelunaraProgressStore.showcase && VelunaraProgressStore.isBadgeUnlocked(it.id) }

    val configuration = LocalConfiguration.current
    val avatarSizeDp = if (configuration.screenWidthDp < 360) 68 else if (configuration.screenWidthDp < 400) 72 else 80
    val cameraBadgeSizeDp = if (avatarSizeDp <= 72) 24 else 28
    val cameraIconSizeDp = if (avatarSizeDp <= 72) 13 else 15

    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(cs.primaryContainer, cs.tertiaryContainer)))
            .liquidGlassChrome(shape = shape, enabled = glass, sheenIntensity = 0.6f)
    ) {
        if (glass) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(cs.surface.copy(alpha = 0.22f))
            )
        }
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "VELUNARA EXPLORER",
                    style = VelunaraText.sectionHeader.copy(letterSpacing = 2.sp),
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = ExpressiveButtonShape,
                    color = cs.surfaceContainerHighest.copy(alpha = 0.95f),
                    contentColor = cs.onSurface
                ) {
                    Text(
                        "LV $level",
                        Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = VelunaraText.badge
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.bouncyClickable { onAvatarClick() },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    ProfileAvatarDisplay(profile = profile, sizeDp = avatarSizeDp)
                    Surface(
                        shape = ExpressiveButtonShape,
                        color = cs.primary,
                        contentColor = cs.onPrimary,
                        modifier = Modifier.size(cameraBadgeSizeDp.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(cameraIconSizeDp.dp))
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 16.sp,
                                maxFontSize = MaterialTheme.typography.titleLarge.fontSize,
                                stepSize = 1.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(ExpressiveButtonShape)
                                .bouncyClickable { onEditName() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.progress_edit_name),
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${VelunaraXp.title(level)} • ${fmt(xp)} XP",
                        style = VelunaraText.pageSubtitle,
                        color = cs.onPrimaryContainer.copy(alpha = 0.95f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(ExpressiveButtonShape)
                    .background(cs.surface.copy(alpha = 0.55f))
            ) {
                val barProgress = progress.coerceIn(0f, 1f)
                val fillWidth = when {
                    xp <= 0L -> 0.dp
                    barProgress <= 0f -> 10.dp
                    else -> (maxWidth * barProgress).coerceAtLeast(10.dp)
                }
                if (fillWidth > 0.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(fillWidth)
                            .clip(ExpressiveButtonShape)
                            .background(cs.primary)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${fmt(xp - VelunaraXp.start(level))} / ${fmt(VelunaraXp.step(level))} XP to level ${level + 1}",
                style = VelunaraText.caption,
                color = cs.onPrimaryContainer.copy(alpha = 0.92f)
            )
            Spacer(Modifier.height(14.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isNarrow = maxWidth < 340.dp
                val since = VelunaraProgressStore.since
                val sinceText = if (since > 0) {
                    stringResource(
                        R.string.progress_since,
                        SimpleDateFormat("MMM yyyy", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(since))
                    )
                } else null

                if (isNarrow && sinceText != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showcased.isEmpty()) {
                                Text(
                                    stringResource(R.string.progress_pin_hint),
                                    style = VelunaraText.caption,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                showcased.forEach {
                                    Surface(
                                        shape = ExpressiveButtonShape,
                                        color = cs.surface,
                                        contentColor = cs.primary,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(badgeIcon(it.id), it.title, Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            sinceText,
                            style = VelunaraText.badge,
                            color = cs.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showcased.isEmpty()) {
                                Text(
                                    stringResource(R.string.progress_pin_hint),
                                    style = VelunaraText.caption,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                showcased.forEach {
                                    Surface(
                                        shape = ExpressiveButtonShape,
                                        color = cs.surface,
                                        contentColor = cs.primary,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(badgeIcon(it.id), it.title, Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (sinceText != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                sinceText,
                                style = VelunaraText.badge,
                                color = cs.onPrimaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VelunaraStatTiles(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    data class Tile(val icon: ImageVector, val value: Long, val label: String, val bg: androidx.compose.ui.graphics.Color, val fg: androidx.compose.ui.graphics.Color)
    val tiles = listOf(
        Tile(Icons.Rounded.Tab, VelunaraProgressStore.counter(VelunaraCounter.TABS_OPENED), "Tabs opened", cs.secondaryContainer, cs.onSecondaryContainer),
        Tile(Icons.Rounded.Download, VelunaraProgressStore.counter(VelunaraCounter.DOWNLOADS), "Downloads", cs.tertiaryContainer, cs.onTertiaryContainer),
        Tile(Icons.Rounded.Shield, VelunaraProgressStore.counter(VelunaraCounter.SITES_BLOCKED), "Blocked", cs.primaryContainer, cs.onPrimaryContainer),
        Tile(Icons.Rounded.Bolt, VelunaraProgressStore.xp, "XP earned", cs.errorContainer, cs.onErrorContainer),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t ->
                    Surface(shape = RoundedCornerShape(28.dp), color = t.bg, contentColor = t.fg, modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(t.icon, null, Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(fmt(t.value), style = VelunaraText.value, maxLines = 1)
                                Text(t.label, style = VelunaraText.caption, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraRewardsCatalogCard(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val total = VelunaraUnlockable.values().size
    val unlockedCount = VelunaraUnlockable.values().count { VelunaraProgressStore.isUnlocked(ctx, it) }
    val p by animateFloatAsState(unlockedCount / total.toFloat(), MaterialTheme.motionScheme.slowEffectsSpec(), label = "rewardsBar")

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().bouncyClickable { onOpen() }
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("XP Rewards & Unlocks", style = VelunaraText.cardTitle)
                    Text("$unlockedCount of $total features unlocked", style = VelunaraText.cardBody, color = cs.onSurfaceVariant)
                }
                Surface(
                    shape = ExpressiveButtonShape,
                    color = cs.tertiaryContainer,
                    contentColor = cs.onTertiaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LockOpen, "View Unlocks")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { p },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(ExpressiveButtonShape),
                color = cs.tertiary,
                trackColor = cs.surfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VelunaraUnlockable.values().take(5).forEach { u ->
                    val unlocked = VelunaraProgressStore.isUnlocked(ctx, u)
                    Surface(
                        shape = ExpressiveButtonShape,
                        color = if (unlocked) cs.primaryContainer else cs.surfaceContainerHighest,
                        contentColor = if (unlocked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (unlocked) unlockableIcon(u.iconName) else Icons.Rounded.Lock,
                                contentDescription = u.title,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(b: VelunaraBadge, size: Dp) {
    val cs = MaterialTheme.colorScheme
    val unlocked = VelunaraProgressStore.isBadgeUnlocked(b.id)
    Surface(
        shape = ExpressiveButtonShape,
        color = if (unlocked) cs.primaryContainer else cs.surfaceContainerHighest,
        contentColor = if (unlocked) cs.onPrimaryContainer else cs.onSurfaceVariant,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(if (unlocked) badgeIcon(b.id) else Icons.Rounded.Lock, b.title, Modifier.size(size * 0.5f))
        }
    }
}

private fun unlockableIcon(name: String): ImageVector = when (name) {
    "BlurOn" -> Icons.Rounded.BlurOn
    "FontDownload" -> Icons.Rounded.FontDownload
    "Tune" -> Icons.Rounded.Tune
    "Movie" -> Icons.Rounded.Movie
    "ScreenRotation" -> Icons.Rounded.ScreenRotation
    "AutoAwesome" -> Icons.Rounded.AutoAwesome
    "Vibration" -> Icons.Rounded.Vibration
    "AppShortcut" -> Icons.Rounded.AppShortcut
    else -> Icons.Rounded.Stars
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraRewardsSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var focus by remember { mutableStateOf(VelunaraUnlockable.values().first()) }

    VelunaraSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            val total = VelunaraUnlockable.values().size
            val unlockedCount = VelunaraUnlockable.values().count { VelunaraProgressStore.isUnlocked(ctx, it) }
            Text(
                "XP Rewards & Features ($unlockedCount/$total)",
                style = VelunaraText.sheetTitle
            )
            Spacer(Modifier.height(12.dp))

            val isUnlocked = VelunaraProgressStore.isUnlocked(ctx, focus)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (isUnlocked) cs.primaryContainer else cs.secondaryContainer,
                contentColor = if (isUnlocked) cs.onPrimaryContainer else cs.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = ExpressiveButtonShape,
                            color = cs.surface.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isUnlocked) unlockableIcon(focus.iconName) else Icons.Rounded.Lock,
                                    null,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(focus.title, style = VelunaraText.cardTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(
                                if (isUnlocked) "Unlocked & Active" else "Locked",
                                style = VelunaraText.badge,
                                color = if (isUnlocked) cs.primary else cs.error
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(focus.description, style = VelunaraText.cardBody)
                    Spacer(Modifier.height(12.dp))
                    if (!isUnlocked) {
                        val remaining = VelunaraProgressStore.getRemainingRequirement(ctx, focus)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surface.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                remaining,
                                style = VelunaraText.caption,
                                color = cs.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.heightIn(max = 320.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VelunaraUnlockable.values(), key = { it.name }) { u ->
                    val unlocked = VelunaraProgressStore.isUnlocked(ctx, u)
                    Column(
                        Modifier.bouncyClickable { focus = u },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = ExpressiveButtonShape,
                            color = if (unlocked) cs.primaryContainer else cs.surfaceContainerHighest,
                            contentColor = if (unlocked) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (unlocked) unlockableIcon(u.iconName) else Icons.Rounded.Lock,
                                    u.title,
                                    Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            u.title,
                            style = VelunaraText.badge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VelunaraBadgeCollectionCard(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val total = VELUNARA_BADGES.size
    val got = VELUNARA_BADGES.count { VelunaraProgressStore.isBadgeUnlocked(it.id) }
    val p by animateFloatAsState(got / total.toFloat(), MaterialTheme.motionScheme.slowEffectsSpec(), label = "badgeBar")
    Surface(
        shape = RoundedCornerShape(32.dp), color = cs.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().bouncyClickable { onOpen() }
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Badge collection", style = VelunaraText.cardTitle)
                    Text("$got of $total unlocked", style = VelunaraText.cardBody, color = cs.onSurfaceVariant)
                }
                Surface(shape = ExpressiveButtonShape, color = cs.primaryContainer, contentColor = cs.onPrimaryContainer, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Open badges") }
                }
            }
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VELUNARA_BADGES.take(5).forEach { BadgeChip(it, 48.dp) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraBadgesSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var focus by remember { mutableStateOf(VELUNARA_BADGES.first()) }
    VelunaraSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            val got = VELUNARA_BADGES.count { VelunaraProgressStore.isBadgeUnlocked(it.id) }
            Text("Badges  $got/${VELUNARA_BADGES.size}", style = VelunaraText.sheetTitle)
            Spacer(Modifier.height(12.dp))
            val unlocked = VelunaraProgressStore.isBadgeUnlocked(focus.id)
            val (cur, goal) = VelunaraProgressStore.badgeProgress(focus)
            Surface(shape = RoundedCornerShape(28.dp), color = cs.secondaryContainer, contentColor = cs.onSecondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text(focus.title, style = VelunaraText.cardTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(focus.hint, style = VelunaraText.cardBody)
                    Spacer(Modifier.height(8.dp))
                    if (unlocked) {
                        val pinned = focus.id in VelunaraProgressStore.showcase
                        VelunaraLiquidButton(
                            onClick = { VelunaraProgressStore.toggleShowcase(ctx, focus.id) },
                            variant = VelunaraButtonVariant.Tonal
                        ) {
                            Text(if (pinned) "Unpin from card" else "Pin to card (max 3)")
                        }
                    } else {
                        LinearProgressIndicator(
                            progress = { (cur.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(ExpressiveButtonShape)
                        )
                        Text("${fmt(cur)} / ${fmt(goal)}", style = VelunaraText.caption, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4), modifier = Modifier.heightIn(max = 360.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(VELUNARA_BADGES, key = { it.id }) { b ->
                    Column(Modifier.bouncyClickable { focus = b }, horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgeChip(b, 64.dp)
                        Text(b.title, style = VelunaraText.badge, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

// Place once on the page. Shows a dialog when a badge was just earned.
@Composable
fun VelunaraBadgeUnlockHost() {
    val fresh = VelunaraProgressStore.newlyUnlocked
    if (fresh.isEmpty()) return
    val badges = VELUNARA_BADGES.filter { it.id in fresh }
    if (badges.isEmpty()) { VelunaraProgressStore.consumeNewBadges(); return }
    VelunaraMaterialAlertDialog(
        onDismissRequest = { VelunaraProgressStore.consumeNewBadges() },
        icon = { Icon(badgeIcon(badges.first().id), null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(if (badges.size == 1) "Badge unlocked" else "${badges.size} badges unlocked") },
        text = { Text(badges.joinToString("\n") { "${it.title}: ${it.hint}" }) },
        confirmButton = {
            VelunaraLiquidButton(
                onClick = { VelunaraProgressStore.consumeNewBadges() },
                variant = VelunaraButtonVariant.Filled
            ) {
                Text("Nice")
            }
        }
    )
}

// Dialog for Encrypted `.pt` Backup and Restore with dedicated password protection.
@Composable
fun VelunaraXpBackupRestoreDialog(
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf<String?>(null) } // null = choose, "export" or "restore"
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // SAF Launchers
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            val result = VelunaraXpBackupEngine.exportEncryptedBackup(ctx, uri, password)
            if (result.isSuccess) {
                com.velunara.browser.view.VelunaraToast.show(ctx, "Encrypted backup saved (.pt)")
                onMessage("XP & Achievements backed up successfully!")
                onDismiss()
            } else {
                errorMessage = result.exceptionOrNull()?.message ?: "Export failed"
            }
        }
    }

    val restoreLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val result = VelunaraXpBackupEngine.restoreEncryptedBackup(ctx, uri, password)
            if (result.isSuccess) {
                com.velunara.browser.view.VelunaraToast.show(ctx, "XP & Achievements successfully restored! 🎉")
                onMessage("Restored successfully from .pt backup!")
                onDismiss()
            } else {
                errorMessage = result.exceptionOrNull()?.message ?: "Restore failed: incorrect password"
            }
        }
    }

    VelunaraMaterialAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.EnhancedEncryption, null, tint = MaterialTheme.colorScheme.primary) },
        title = {
            Text(
                when (mode) {
                    "export" -> "Export Encrypted Backup (.pt)"
                    "restore" -> "Restore from .pt Backup"
                    else -> "XP & Rewards Backup"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == null) {
                    Text(
                        "Safely export or restore your XP, levels, unlocked features, badges, and quest stats using AES-256-GCM encryption with your own dedicated password.",
                        style = VelunaraText.dialogBody
                    )
                    Spacer(Modifier.height(4.dp))
                    VelunaraLiquidButton(
                        onClick = { mode = "export"; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        variant = VelunaraButtonVariant.Filled
                    ) {
                        Icon(Icons.Rounded.CloudUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Encrypted Backup (.pt)")
                    }
                    VelunaraLiquidButton(
                        onClick = { mode = "restore"; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        variant = VelunaraButtonVariant.Tonal
                    ) {
                        Icon(Icons.Rounded.CloudDownload, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Restore from .pt Backup")
                    }
                } else if (mode == "export") {
                    Text("Enter a dedicated password to encrypt your .pt backup file:", style = VelunaraText.dialogBody)
                    com.velunara.browser.ui.kit.TextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null },
                        label = { Text("Backup Password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
    colors = com.velunara.browser.ui.containment.velunaraFilledTextFieldColors()
)
                    com.velunara.browser.ui.kit.TextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMessage = null },
                        label = { Text("Confirm Password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
    colors = com.velunara.browser.ui.containment.velunaraFilledTextFieldColors()
)
                } else if (mode == "restore") {
                    Text("Enter the password used when this .pt backup was created:", style = VelunaraText.dialogBody)
                    com.velunara.browser.ui.kit.TextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null },
                        label = { Text("Password") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
    colors = com.velunara.browser.ui.containment.velunaraFilledTextFieldColors()
)
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error, style = VelunaraText.caption)
                }
            }
        },
        confirmButton = {
            if (mode == "export") {
                VelunaraLiquidButton(
                    onClick = {
                        if (password.length < 4) {
                            errorMessage = "Password must be at least 4 characters"
                        } else if (password != confirmPassword) {
                            errorMessage = "Passwords do not match"
                        } else {
                            val fileName = "velunara_xp_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.pt"
                            exportLauncher.launch(fileName)
                        }
                    },
                    variant = VelunaraButtonVariant.Filled
                ) {
                    Text("Select Destination")
                }
            } else if (mode == "restore") {
                VelunaraLiquidButton(
                    onClick = {
                        if (password.isBlank()) {
                            errorMessage = "Please enter password"
                        } else {
                            restoreLauncher.launch(arrayOf("*/*", "application/octet-stream"))
                        }
                    },
                    variant = VelunaraButtonVariant.Filled
                ) {
                    Text("Select .pt File")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (mode != null) mode = null else onDismiss() }) {
                Text(if (mode != null) "Back" else "Cancel")
            }
        }
    )
}

