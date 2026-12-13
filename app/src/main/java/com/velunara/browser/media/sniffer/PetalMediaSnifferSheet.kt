package com.velunara.browser.media.sniffer

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import com.velunara.browser.ui.kit.Button
import com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ButtonDefaults
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.containment.VelunaraSheetPill
import com.velunara.browser.ui.containment.VelunaraSheetIconPill
import com.velunara.browser.ui.containment.VelunaraSheetTone
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.view.VelunaraToast
import androidx.compose.material3.ExperimentalMaterial3Api
import com.velunara.browser.ui.kit.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.velunara.browser.ui.kit.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.velunara.browser.ui.components.ExpressiveSplitButton
import com.velunara.browser.ui.components.SplitButtonVariant
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.velunara.browser.compose.downloads.VelunaraFetchDownloadBridge
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.compose.material3.Icon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraMediaSnifferOverlay(
    context: android.content.Context,
    currentPageUrl: String = "",
    onPlay: (MediaInterceptor.MediaPlaybackRequest) -> Unit
) {
    val sp = remember { androidx.preference.PreferenceManager.getDefaultSharedPreferences(context) }
    val detectBackground = remember { sp.getBoolean("sp_media_detect_background", true) }
    val autoOpenPanel = remember { sp.getBoolean("sp_media_auto_open_panel", false) }

    val media by VelunaraMediaSniffer.interceptor.playableMedia.collectAsStateWithLifecycle()
    var sheetOpen by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    val isSearchOrInternal = remember(currentPageUrl) {
        VelunaraMediaSniffer.interceptor.isSearchEngineOrInternalUrl(currentPageUrl)
    }

    LaunchedEffect(currentPageUrl, media) {
        dismissed = false
        if (autoOpenPanel && !isSearchOrInternal && media.isNotEmpty()) {
            sheetOpen = true
        }
    }

    val isVisible = detectBackground && !isSearchOrInternal && media.isNotEmpty() && !dismissed

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically { -it } + fadeIn(animationSpec = VelunaraSpring.calm()) + scaleIn(initialScale = .92f),
        exit  = slideOutVertically { -it } + fadeOut(animationSpec = VelunaraSpring.calm()) + scaleOut(targetScale = .92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
        val bannerShape = RoundedCornerShape(24.dp)
        Surface(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .liquidGlassChrome(
                    shape = bannerShape,
                    enabled = isGlass,
                    sheenIntensity = 0.65f,
                    pressFx = true
                ),
            shape = bannerShape,
            color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = if (isGlass) 0.dp else 6.dp,
            shadowElevation = if (isGlass) 0.dp else 2.dp,
            border = null
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(ExpressiveButtonShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Media found",
                        style = VelunaraText.cardTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${media.size} source${if (media.size == 1) "" else "s"} on this page",
                        style = VelunaraText.cardBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { sheetOpen = true },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ui_view),
                        style = VelunaraText.button
                    )
                }
                IconButton(
                    onClick = { dismissed = true },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(ExpressiveButtonShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (sheetOpen) {
        com.velunara.browser.media.ytdlp.VelunaraMediaGrabberSheet(
            pageUrl = currentPageUrl,
            onDismiss = { sheetOpen = false },
            onPlayVideo = { videoUrl ->
                onPlay(
                    MediaInterceptor.MediaPlaybackRequest(
                        url = videoUrl,
                        mimeType = "video/mp4",
                        mediaType = MediaInterceptor.MediaType.MP4
                    )
                )
            }
        )
    }
}


private fun formatMediaSize(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(java.util.Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VelunaraMediaSheet(
    media: List<MediaInterceptor.DetectedMedia>,
    currentPageUrl: String,
    context: android.content.Context,
    onPlay: (MediaInterceptor.MediaPlaybackRequest) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = onDismiss,
        blurSurface = com.velunara.browser.ui.blur.VelunaraBlurSurface.MEDIA,
        title = stringResource(R.string.ui_media_sources)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Passive sniffer streams
            if (media.isNotEmpty()) {
                item {
                    val directItems = remember(media) {
                        media.filter { it.type != MediaInterceptor.MediaType.HLS && it.type != MediaInterceptor.MediaType.DASH }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.ui_media_sources),
                                style = VelunaraText.sheetTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.ui_detected_without_interrupting_playback),
                                style = VelunaraText.pageSubtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (directItems.size > 1) {
                            VelunaraSheetPill(
                                text = stringResource(R.string.ui_all, directItems.size),
                                icon = Icons.Rounded.Download,
                                tone = VelunaraSheetTone.Primary,
                                minHeight = 44.dp,
                                onClick = {
                                    directItems.forEach { directItem ->
                                        VelunaraMediaSniffer.download(context, directItem)
                                    }
                                    VelunaraToast.show(context, "Queued ${directItems.size} downloads")
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        media.forEachIndexed { index, item ->
                            val position = com.velunara.browser.ui.containment.velunaraGroupPositionFor(index, media.size)
                            val isAudio = item.type == MediaInterceptor.MediaType.AUDIO
                            val isStream = item.type == MediaInterceptor.MediaType.HLS || item.type == MediaInterceptor.MediaType.DASH
                            val sizeStr = formatMediaSize(item.sizeBytes)

                            val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
                            val itemShape = com.velunara.browser.ui.containment.velunaraGroupShape(position)
                            Surface(
                                shape = itemShape,
                                color = com.velunara.browser.ui.containment.velunaraGroupSurfaceColor(),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (isGlass) Modifier.liquidGlassChrome(itemShape, enabled = true, sheenIntensity = 0.5f, pressFx = true) else Modifier)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                            icon = if (isAudio) Icons.Rounded.Audiotrack else Icons.Rounded.VideoLibrary,
                                            container = if (isAudio) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                            tint = if (isAudio) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                            size = 42.dp,
                                            iconSize = 22.dp
                                        )

                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    item.quality ?: item.type.name,
                                                    style = VelunaraText.listItemTitle,
                                                    maxLines = 2,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                item.title ?: item.url
                                                    .substringAfterLast('/').substringBefore('?')
                                                    .ifBlank { "Media stream" },
                                                style = VelunaraText.listItemMeta,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        Surface(
                                            shape = com.velunara.browser.ui.containment.VelunaraContainmentShapes.Pill,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                                        ) {
                                            Text(
                                                text = item.type.name + (if (sizeStr != null) " • $sizeStr" else ""),
                                                style = VelunaraText.badge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Action bar with responsive buttons and dedicated copy icon button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VelunaraSheetPill(
                                            text = stringResource(R.string.ui_play),
                                            icon = Icons.Rounded.PlayArrow,
                                            tone = VelunaraSheetTone.Primary,
                                            minHeight = 52.dp,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onPlay(item.toPlaybackRequest()); onDismiss() }
                                        )

                                        if (!isStream) {
                                            VelunaraSheetPill(
                                                text = stringResource(R.string.ui_download),
                                                icon = Icons.Rounded.Download,
                                                tone = VelunaraSheetTone.Tertiary,
                                                minHeight = 52.dp,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    VelunaraMediaSniffer.download(context, item, onEnqueued = { onDismiss() })
                                                }
                                            )
                                        }

                                        VelunaraSheetIconPill(
                                            icon = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.ui_copy),
                                            minHeight = 52.dp,
                                            modifier = Modifier.size(52.dp),
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                val clip = ClipData.newPlainText("Media URL", item.url)
                                                clipboard?.setPrimaryClip(clip)
                                                VelunaraToast.show(context, "Media link copied")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
