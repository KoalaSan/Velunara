package com.velunara.browser.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.live.LiveActionItem
import com.velunara.browser.live.VelunaraLiveActionBus
import com.velunara.browser.media.VelunaraMediaSessionService

/**
 * Compact in-app media island for web audio/video owned by the active Velunara tab.
 * It deliberately consumes only the browser's MediaSession state; it never reads or
 * controls media from another Android application.
 */
@Composable
fun VelunaraMediaIsland(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val state by VelunaraLiveActionBus.state.collectAsStateWithLifecycle()
    val media = (state.primary as? LiveActionItem.Media)
        ?: (state.secondary as? LiveActionItem.Media)
    val show = visible && media != null

    AnimatedVisibility(
        visible = show,
        enter = slideInVertically { -it / 2 } + fadeIn() + scaleIn(initialScale = 0.94f),
        exit = slideOutVertically { -it / 2 } + fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        val item = media ?: return@AnimatedVisibility
        val progress = if (item.durationMs > 0L) {
            (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = { VelunaraMediaSessionService.skipActiveMedia(-10) }) {
                        Icon(Icons.Rounded.FastRewind, contentDescription = stringResource(R.string.media_seek_back))
                    }
                    IconButton(onClick = { VelunaraMediaSessionService.toggleActiveMedia() }) {
                        Icon(
                            if (item.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (item.isPlaying) R.string.ui_pause else R.string.ui_play),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                        Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { VelunaraMediaSessionService.skipActiveMedia(10) }) {
                        Icon(Icons.Rounded.FastForward, contentDescription = stringResource(R.string.media_seek_forward))
                    }
                }
                if (item.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        }
    }
}
