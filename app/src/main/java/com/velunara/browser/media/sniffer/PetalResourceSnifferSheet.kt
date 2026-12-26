package com.velunara.browser.media.sniffer

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.media.VelunaraVideoPlayerOverlayBridge
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.velunara.browser.ui.components.VelunaraSpring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.containment.velunaraSheetSurface
import com.velunara.browser.ui.containment.VelunaraSheetPill
import com.velunara.browser.ui.containment.VelunaraSheetTone
import androidx.compose.foundation.shape.CircleShape
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velunara.browser.R
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.ui.containment.VelunaraFilterChip
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.view.VelunaraToast

/**
 * Soul Browser-Style Sniffer Bottom Sheet.
 * Displays categorized media & documents (All, Video, Audio, Image, Document)
 * with batch download, individual playback, link copying, and Liquid Glass chrome.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraResourceSnifferSheet(
    onDismiss: () -> Unit,
    onPlayVideo: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val resources by VelunaraNativeSnifferEngine.currentTabResources.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(VelunaraResourceCategory.ALL) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filteredResources = remember(resources, selectedCategory) {
        if (selectedCategory == VelunaraResourceCategory.ALL) {
            resources
        } else {
            resources.filter { it.category == selectedCategory }
        }
    }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Header: Title & Resource count & Select All toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .velunaraSheetSurface(
                                com.velunara.browser.ui.theme.SmoothRoundedShape(22.dp),
                                MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TravelExplore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Resource Sniffer",
                            style = VelunaraText.sheetTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${filteredResources.size} detected (${selectedIds.size} selected)",
                            style = VelunaraText.pageSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (filteredResources.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                                if (selectedIds.size == filteredResources.size) {
                                    selectedIds.clear()
                                } else {
                                    selectedIds.clear()
                                    selectedIds.addAll(filteredResources.map { it.id })
                                }
                            }
                        ) {
                            Text(
                                text = if (selectedIds.size == filteredResources.size) "Deselect" else "Select All",
                                style = VelunaraText.button
                            )
                        }
                    }
                }
            }

            // Category Filter Pills (Soul-style tabs: All, Video, Audio, Image, Doc)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VelunaraResourceCategory.values(), key = { it.name }) { category ->
                    val count = if (category == VelunaraResourceCategory.ALL) {
                        resources.size
                    } else {
                        resources.count { it.category == category }
                    }

                    val shape = ExpressiveButtonShape

                    val icon = when (category) {
                        VelunaraResourceCategory.ALL -> Icons.Rounded.Category
                        VelunaraResourceCategory.VIDEO -> Icons.Rounded.PlayCircle
                        VelunaraResourceCategory.AUDIO -> Icons.Rounded.Audiotrack
                        VelunaraResourceCategory.SUBTITLE -> Icons.Rounded.Subtitles
                        VelunaraResourceCategory.IMAGE -> Icons.Rounded.Image
                        VelunaraResourceCategory.DOCUMENT -> Icons.Rounded.Description
                    }

                    val isSelected = selectedCategory == category

                    VelunaraFilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategory = category
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(shape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = "${category.label} ($count)",
                                maxLines = 1,
                                style = VelunaraText.chip.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Resource List
            if (filteredResources.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No ${selectedCategory.label.lowercase()} streams found yet",
                            style = VelunaraText.emptyState,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 400.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredResources, key = { it.id }) { item ->
                        val isSelected = selectedIds.contains(item.id)
                        SniffedResourceRow(
                            resource = item,
                            isSelected = isSelected,
                            onToggleSelect = {
                                if (isSelected) selectedIds.remove(item.id) else selectedIds.add(item.id)
                            },
                            onPlay = {
                                onDismiss()
                                if (onPlayVideo != null) {
                                    onPlayVideo(item.url)
                                } else {
                                    VelunaraVideoPlayerOverlayBridge.launchPreviewPlayer(
                                        context = context,
                                        mediaUrl = item.url,
                                        title = item.title,
                                        mimeType = item.mimeType,
                                        startInPip = false
                                    )
                                }
                            },
                            onPip = {
                                onDismiss()
                                VelunaraVideoPlayerOverlayBridge.launchPreviewPlayer(
                                    context = context,
                                    mediaUrl = item.url,
                                    title = item.title,
                                    mimeType = item.mimeType,
                                    startInPip = true
                                )
                            },
                            onDownload = {
                                VelunaraNativeSnifferEngine.downloadResource(context, item)
                                VelunaraToast.show(context, "Download enqueued")
                            },
                            onCopyUrl = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("URL", item.url))
                                VelunaraToast.show(context, "URL copied")
                            }
                        )
                    }
                }
            }

            // Bottom Batch Action floating bar (Download selected / Copy selected)
            AnimatedVisibility(
                visible = selectedIds.isNotEmpty(),
                enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()) + slideInVertically { it / 2 },
                exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm()) + slideOutVertically { it / 2 }
            ) {
                val dockShape = RoundedCornerShape(24.dp)
                Surface(
                    shape = dockShape,
                    color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    shadowElevation = if (isGlass) 0.dp else 4.dp,
                    border = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .liquidGlassChrome(
                            shape = dockShape,
                            enabled = isGlass,
                            sheenIntensity = 0.75f,
                            pressFx = true
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(ExpressiveButtonShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${selectedIds.size}",
                                    style = VelunaraText.badge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "${selectedIds.size} selected",
                                style = VelunaraText.sheetTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VelunaraSheetPill(
                                text = "Copy URLs",
                                icon = Icons.Rounded.ContentCopy,
                                tone = VelunaraSheetTone.Secondary,
                                modifier = Modifier.weight(0.42f),
                                onClick = {
                                    val urls = filteredResources.filter { selectedIds.contains(it.id) }.joinToString("\n") { it.url }
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("URLs", urls))
                                    VelunaraToast.show(context, "Copied ${selectedIds.size} links")
                                }
                            )
                            VelunaraSheetPill(
                                text = "Download",
                                icon = Icons.Rounded.Download,
                                tone = VelunaraSheetTone.Primary,
                                modifier = Modifier.weight(0.58f),
                                onClick = {
                                    val toDownload = filteredResources.filter { selectedIds.contains(it.id) }
                                    VelunaraNativeSnifferEngine.downloadBatch(context, toDownload)
                                    VelunaraToast.show(context, "Downloading ${toDownload.size} items")
                                    selectedIds.clear()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SniffedResourceRow(
    resource: SniffedResource,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onPlay: () -> Unit,
    onPip: () -> Unit,
    onDownload: () -> Unit,
    onCopyUrl: () -> Unit
) {
    val categoryIcon: ImageVector = when (resource.category) {
        VelunaraResourceCategory.VIDEO -> Icons.Rounded.PlayCircle
        VelunaraResourceCategory.AUDIO -> Icons.Rounded.Audiotrack
        VelunaraResourceCategory.SUBTITLE -> Icons.Rounded.Subtitles
        VelunaraResourceCategory.IMAGE -> Icons.Rounded.Image
        VelunaraResourceCategory.DOCUMENT -> Icons.Rounded.Description
        VelunaraResourceCategory.ALL -> Icons.Rounded.Attachment
    }

    val categoryShape = ExpressiveButtonShape

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val itemShape = RoundedCornerShape(30.dp)
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.98f else 1.0f,
        animationSpec = VelunaraSpring.calm(),
        label = "item_scale"
    )

    Surface(
        shape = itemShape,
        color = if (isGlass) {
            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
            else velunaraGroupSurfaceColor()
        } else {
            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceContainerHigh
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .liquidGlassChrome(
                shape = itemShape,
                enabled = isGlass,
                sheenIntensity = 0.5f,
                pressFx = true
            )
            .clickable { onToggleSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(categoryShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = resource.title,
                    style = VelunaraText.listItemTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = resource.fileExtension,
                            style = VelunaraText.badge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (resource.displaySize.isNotBlank()) {
                        Text(
                            text = resource.displaySize,
                            style = VelunaraText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Action Icons
            if (resource.category == VelunaraResourceCategory.VIDEO || resource.category == VelunaraResourceCategory.AUDIO) {
                FilledTonalIconButton(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onPip,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = if (isGlass) 0.6f else 1f),
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = "Picture in Picture",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onDownload,
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isGlass) 0.6f else 1f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download",
                    modifier = Modifier.size(19.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onCopyUrl,
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (isGlass) 0.6f else 1f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy URL",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
