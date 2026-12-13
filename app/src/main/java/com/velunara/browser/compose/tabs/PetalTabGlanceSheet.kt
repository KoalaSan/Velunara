package com.velunara.browser.compose.tabs

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.unit.VelunaraAndroidUtils
import androidx.compose.material3.Icon
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalConfiguration
import com.velunara.browser.ui.theme.SmoothRoundedShape
import com.velunara.browser.ui.containment.VelunaraSheetPill
import com.velunara.browser.ui.containment.VelunaraSheetIconPill
import com.velunara.browser.ui.containment.VelunaraSheetHeader
import com.velunara.browser.ui.containment.VelunaraSheetActionRow
import com.velunara.browser.ui.containment.VelunaraSheetSegment
import com.velunara.browser.ui.containment.VelunaraSheetSegmentedBar
import com.velunara.browser.ui.containment.VelunaraSheetTone
import com.velunara.browser.ui.containment.VelunaraSheetCard
import com.velunara.browser.ui.containment.VelunaraSheetSectionLabel
import com.velunara.browser.ui.containment.velunaraSheetSurface

// Zen Browser-style Tab Glance (Peek Sheet). Shows high-resolution tab preview and 8-action contextual quick-dispatch dock.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VelunaraTabGlanceSheet(
    tab: VelunaraTabItem,
    availableWorkspaces: List<VelunaraWorkspace> = emptyList(),
    availableGroups: List<VelunaraTabGroup> = emptyList(),
    showWorkspaceChips: Boolean = true,
    onDismiss: () -> Unit,
    onSelectTab: (VelunaraTabItem) -> Unit,
    onSplitTab: (VelunaraTabItem) -> Unit,
    onTogglePin: (VelunaraTabItem) -> Unit,
    onMoveToWorkspace: (VelunaraTabItem, String) -> Unit,
    onMoveToGroup: (VelunaraTabItem, String?) -> Unit,
    onToggleMute: (VelunaraTabItem) -> Unit,
    onDuplicateTab: (VelunaraTabItem) -> Unit,
    onCloseTab: (VelunaraTabItem) -> Unit
) {
    var showWorkspacePicker by remember { mutableStateOf(false) }
    var showGroupPicker by remember { mutableStateOf(false) }

    var page by remember { mutableIntStateOf(0) }
    val maxBody = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    // Gecko can expose the English placeholder for a newly-created tab even when the
    // application is Spanish. Keep that implementation detail out of the visible sheet.
    val localizedNewTab = stringResource(
        if (tab.isIncognito) R.string.ui_new_private_incognito_tab else R.string.ui_new_tab
    )
    val rawTitle = tab.title.trim()
    val displayTitle = if (
        rawTitle.isBlank() ||
            rawTitle.equals("New Tab", ignoreCase = true) ||
            rawTitle.equals("New Incognito Tab", ignoreCase = true)
    ) localizedNewTab else rawTitle

    VelunaraSheet(
        onDismissRequest = onDismiss,
        blurSurface = com.velunara.browser.ui.blur.VelunaraBlurSurface.TAB_MANAGER,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            VelunaraSheetHeader(
                title = displayTitle,
                subtitle = domain(tab),
                modifier = Modifier.padding(horizontal = 16.dp),
                leading = { GlanceLeading(tab) }
            )

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxBody)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (page == 0) {
                    VelunaraSheetPill(
                        text = stringResource(R.string.tab_menu_open_tab),
                        icon = Icons.Rounded.OpenInNew,
                        tone = VelunaraSheetTone.Primary,
                        minHeight = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onDismiss(); onSelectTab(tab) }
                    )

                    // Compact 3-column action grid: labels stay with their icons and no single
                    // action consumes the entire sheet width.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        maxItemsInEachRow = 3,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlanceCompactAction(
                            text = stringResource(R.string.tab_menu_split_view),
                            icon = Icons.Rounded.VerticalSplit,
                            tone = VelunaraSheetTone.Primary,
                            onClick = { onDismiss(); onSplitTab(tab) },
                        )
                        GlanceCompactAction(
                            text = stringResource(if (tab.isPinned) R.string.tab_menu_unpin else R.string.tab_menu_pin),
                            icon = Icons.Rounded.PushPin,
                            selected = tab.isPinned,
                            onClick = { onTogglePin(tab) },
                        )
                        GlanceCompactAction(
                            text = stringResource(if (tab.isMuted) R.string.tab_menu_unmute else R.string.tab_menu_mute),
                            icon = if (tab.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeMute,
                            onClick = { onToggleMute(tab) },
                        )
                        if (showWorkspaceChips) {
                            GlanceCompactAction(
                                text = stringResource(R.string.tab_menu_workspace),
                                icon = Icons.Rounded.Workspaces,
                                onClick = {
                                    showWorkspacePicker = !showWorkspacePicker
                                    showGroupPicker = false
                                },
                            )
                        }
                        GlanceCompactAction(
                            text = if (tab.groupId != null) (tab.groupTitle ?: stringResource(R.string.tab_menu_group)) else stringResource(R.string.tab_menu_group),
                            icon = Icons.Rounded.Folder,
                            onClick = {
                                showGroupPicker = !showGroupPicker
                                showWorkspacePicker = false
                            },
                        )
                        GlanceCompactAction(
                            text = stringResource(R.string.tab_menu_duplicate),
                            icon = Icons.Rounded.ContentCopy,
                            onClick = { onDismiss(); onDuplicateTab(tab) },
                        )
                        GlanceCompactAction(
                            text = stringResource(R.string.tab_menu_close),
                            icon = Icons.Rounded.Close,
                            tone = VelunaraSheetTone.Danger,
                            onClick = { onDismiss(); onCloseTab(tab) },
                        )
                    }

                    AnimatedVisibility(visible = showWorkspaceChips && showWorkspacePicker, enter = androidx.compose.animation.fadeIn(VelunaraSpring.calm()) + androidx.compose.animation.expandIn(VelunaraSpring.calm()), exit = androidx.compose.animation.fadeOut(VelunaraSpring.calm()) + androidx.compose.animation.shrinkOut(VelunaraSpring.calm())) {
                        GlancePickerCard(title = stringResource(R.string.tab_menu_move_workspace)) {
                            availableWorkspaces.forEach { ws ->
                                val isCurrent = (tab.workspaceId == ws.id) || (tab.workspaceId == null && ws.isDefault)
                                GlancePickerRow(
                                    selected = isCurrent,
                                    onClick = {
                                        onMoveToWorkspace(tab, ws.id)
                                        showWorkspacePicker = false
                                        onDismiss()
                                    }
                                ) {
                                    Icon(
                                        imageVector = getWorkspaceIconVector(ws.iconName),
                                        contentDescription = null,
                                        tint = ws.parseColor(),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = ws.name,
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    if (isCurrent) Text(stringResource(R.string.tab_menu_current), style = VelunaraText.badge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showGroupPicker, enter = androidx.compose.animation.fadeIn(VelunaraSpring.calm()) + androidx.compose.animation.expandIn(VelunaraSpring.calm()), exit = androidx.compose.animation.fadeOut(VelunaraSpring.calm()) + androidx.compose.animation.shrinkOut(VelunaraSpring.calm())) {
                        GlancePickerCard(title = stringResource(R.string.tab_menu_assign_group)) {
                            if (tab.groupId != null) {
                                GlancePickerRow(selected = false, onClick = {
                                    onMoveToGroup(tab, null)
                                    showGroupPicker = false
                                }) {
                                    Text(stringResource(R.string.tab_menu_remove_group), style = VelunaraText.button, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            availableGroups.forEach { grp ->
                                val isCurrent = tab.groupId == grp.id
                                GlancePickerRow(selected = isCurrent, onClick = {
                                    onMoveToGroup(tab, grp.id)
                                    showGroupPicker = false
                                    onDismiss()
                                }) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(grp.parseColor()))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = grp.title,
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                } else {
                    GlanceInfoCard(
                        rows = buildList {
                            add(stringResource(R.string.tab_menu_address) to tab.url)
                            add(stringResource(R.string.tab_menu_site) to domain(tab))
                            add(stringResource(R.string.tab_menu_pinned) to stringResource(if (tab.isPinned) R.string.tab_menu_yes else R.string.app_no))
                            add(stringResource(R.string.tab_menu_audio) to stringResource(if (tab.isMuted) R.string.tab_menu_muted else R.string.tab_menu_on))
                            add(stringResource(R.string.tab_menu_group) to (tab.groupTitle ?: stringResource(R.string.tab_menu_none)))
                            if (showWorkspaceChips) {
                                val ws = availableWorkspaces.firstOrNull { (tab.workspaceId == it.id) || (tab.workspaceId == null && it.isDefault) }
                                add(stringResource(R.string.tab_menu_workspace) to (ws?.name ?: stringResource(R.string.tab_menu_default)))
                            }
                            if (tab.isIncognito) add(stringResource(R.string.tab_menu_mode) to stringResource(R.string.tab_menu_private))
                        }
                    )
                }
                Spacer(Modifier.height(2.dp))
            }

            VelunaraSheetSegmentedBar(
                segments = listOf(
                    VelunaraSheetSegment(stringResource(R.string.tab_menu_options), Icons.Rounded.Menu),
                    VelunaraSheetSegment(stringResource(R.string.tab_menu_info), Icons.Rounded.Info),
                ),
                selectedIndex = page,
                onSelect = { page = it },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .padding(bottom = 6.dp)
            )
        }
    }
}

private fun domain(tab: VelunaraTabItem): String = VelunaraAndroidUtils.domain(tab.url) ?: tab.url

@Composable
private fun GlanceCompactAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tone: VelunaraSheetTone = VelunaraSheetTone.Neutral,
    selected: Boolean = false,
) {
    val background = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        tone == VelunaraSheetTone.Danger -> MaterialTheme.colorScheme.errorContainer
        tone == VelunaraSheetTone.Primary -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val foreground = when {
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        tone == VelunaraSheetTone.Danger -> MaterialTheme.colorScheme.onErrorContainer
        tone == VelunaraSheetTone.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .width(104.dp)
            .heightIn(min = 70.dp)
            .velunaraSheetSurface(RoundedCornerShape(22.dp), background, onClick, role = Role.Button)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = text, tint = foreground, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(
            text = text,
            style = VelunaraText.badge,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GlanceLeading(tab: VelunaraTabItem) {
    val shape = SmoothRoundedShape(24.dp)
    var cached by androidx.compose.runtime.remember(tab.id, tab.isIncognito) {
        androidx.compose.runtime.mutableStateOf(
            tab.previewBitmap?.takeUnless { it.isRecycled }
                ?: com.velunara.browser.unit.TabThumbnailCache.getMemoryOnly(tab.id, tab.isIncognito)?.takeUnless { it.isRecycled }
        )
    }
    androidx.compose.runtime.LaunchedEffect(tab.previewBitmap) {
        tab.previewBitmap?.takeUnless { it.isRecycled }?.let { cached = it }
    }
    androidx.compose.runtime.LaunchedEffect(tab.id, tab.isIncognito) {
        if (cached?.isRecycled != false) {
            com.velunara.browser.unit.TabThumbnailCache.loadFirstAsync(arrayOf(tab.thumbnailKey, tab.id), tab.isIncognito) { b ->
                if (b != null && !b.isRecycled) cached = b
            }
        }
    }
    val bmp = cached ?: tab.faviconBitmap
    Box(
        modifier = Modifier.size(80.dp).clip(shape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = tab.title.ifBlank { domain(tab) },
                contentScale = if (cached != null) ContentScale.Crop else ContentScale.Fit,
                modifier = if (cached != null) Modifier.size(80.dp) else Modifier.size(40.dp)
            )
        } else {
            Text(
                text = tab.title.take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlancePickerCard(title: String, content: @Composable () -> Unit) {
    VelunaraSheetCard {
        VelunaraSheetSectionLabel(title)
        content()
    }
}

@Composable
private fun GlancePickerRow(selected: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .velunaraSheetSurface(
                CircleShape,
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
                onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun GlanceInfoCard(rows: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEachIndexed { i, (label, value) ->
            val shape = when {
                rows.size == 1 -> RoundedCornerShape(24.dp)
                i == 0 -> RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp)
                i == rows.lastIndex -> RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp)
                else -> RoundedCornerShape(8.dp)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .velunaraSheetSurface(shape, MaterialTheme.colorScheme.surfaceContainerHighest, sheen = 0.25f)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Text(label, style = VelunaraText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = VelunaraText.listItemTitle, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

