/*
 * MediaPlayerActivity.kt
 * Standalone activity for Velunara Media Player.
 * Declared with android:label="@string/velunara_media_player_name" so Android's
 * system chooser shows "Velunara Media Player" explicitly when opening media files.
 *
 * Automatically detects whether the opened URI is audio or video:
 *   - Video formats -> VelunaraVideoPlayerScreen (ExoPlayer + M3 Wavy HUD)
 *   - Audio formats -> VelunaraAudioPlayerScreen (Material 3 Expressive Audio Player)
 *
 * Supports:
 *   - Background music playback via VelunaraMediaSessionService foreground service
 *   - Fluid Picture-in-Picture (PiP) mode for both video and music
 *   - Android 12+ (API 31+) gesture Auto-Enter PiP
 *
 * MIT License — Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.activity

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.velunara.browser.media.VelunaraAudioPlayerScreen
import com.velunara.browser.media.VelunaraPipController
import com.velunara.browser.media.VelunaraVideoPlayerScreen
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.unit.VelunaraAndroidUtils

class MediaPlayerActivity : ComponentActivity() {

    companion object {
        const val EXTRA_START_IN_PIP = "com.velunara.browser.media.START_IN_PIP"
    }

    private var isInPip by mutableStateOf(false)
    private var isAudioPlayback = false

    private data class PlaybackInfo(
        val uri: Uri,
        val displayName: String,
        val isAudio: Boolean,
        val initialPositionMs: Long = 0L,
        val initialSpeed: Float = 1.0f
    )

    private var currentPlayback by mutableStateOf<PlaybackInfo?>(null)

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(VelunaraAndroidUtils.applyLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.velunara.browser.unit.VelunaraHighRefreshRateManager.applyHighRefreshRate(this)
        VelunaraAndroidUtils.initTheme(this)
        enableEdgeToEdge()

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val targetUri = extractTargetUri(intent)
        if (targetUri == null) {
            finish()
            return
        }

        val displayName = intent.getStringExtra(Intent.EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: extractDisplayName(targetUri)
        val isAudio = isAudioMedia(targetUri, intent.type)
        isAudioPlayback = isAudio
        val initialPositionMs = intent.getLongExtra(com.velunara.browser.media.handoff.MediaHandoff.EXTRA_HANDOFF_POSITION_MS, 0L)
        val initialSpeed = intent.getFloatExtra(com.velunara.browser.media.handoff.MediaHandoff.EXTRA_HANDOFF_SPEED, 1.0f)

        currentPlayback = PlaybackInfo(targetUri, displayName, isAudio, initialPositionMs, initialSpeed)

        val startInPip = intent.getBooleanExtra(EXTRA_START_IN_PIP, false)
        if (startInPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.post {
                val aspect = if (isAudio) Rational(1, 1) else Rational(16, 9)
                VelunaraPipController.enterPip(this@MediaPlayerActivity, isPlaying = true, aspect)
            }
        }

        setContent {
            val playback = currentPlayback ?: return@setContent
            VelunaraExpressiveTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    androidx.compose.runtime.key(playback.uri) {
                        if (playback.isAudio) {
                            VelunaraAudioPlayerScreen(
                                mediaUri = playback.uri,
                                displayName = playback.displayName,
                                isInPip = isInPip,
                                onPipClick = {
                                    VelunaraPipController.enterPip(this@MediaPlayerActivity, isPlaying = true, Rational(1, 1))
                                },
                                onClose = { finish() }
                            )
                        } else {
                            VelunaraVideoPlayerScreen(
                                videoUri = playback.uri,
                                displayName = playback.displayName,
                                initialPositionMs = playback.initialPositionMs,
                                initialSpeed = playback.initialSpeed,
                                onClose = { finish() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (VelunaraPipController.isAutoPipEnabled(this)) {
            val aspect = if (isAudioPlayback) Rational(1, 1) else Rational(16, 9)
            VelunaraPipController.enterPip(this, isPlaying = true, aspect)
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isInPictureInPictureMode) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetUri = extractTargetUri(intent) ?: return
        val displayName = intent.getStringExtra(Intent.EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: extractDisplayName(targetUri)
        val isAudio = isAudioMedia(targetUri, intent.type)
        isAudioPlayback = isAudio
        val initialPositionMs = intent.getLongExtra(com.velunara.browser.media.handoff.MediaHandoff.EXTRA_HANDOFF_POSITION_MS, 0L)
        val initialSpeed = intent.getFloatExtra(com.velunara.browser.media.handoff.MediaHandoff.EXTRA_HANDOFF_SPEED, 1.0f)
        currentPlayback = PlaybackInfo(targetUri, displayName, isAudio, initialPositionMs, initialSpeed)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    override fun onStop() {
        super.onStop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) {
            finishAndRemoveTask()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun extractTargetUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> intent.data
        }
    }

    private fun extractDisplayName(uri: Uri): String {
        var name: String? = null
        if ("content".equals(uri.scheme, ignoreCase = true)) {
            try {
                contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx != -1) {
                            name = cursor.getString(idx)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return name ?: uri.lastPathSegment ?: "Media"
    }

    private fun isAudioMedia(uri: Uri, mimeType: String?): Boolean {
        if (mimeType != null) {
            val lowerMime = mimeType.lowercase()
            if (lowerMime.startsWith("audio/")) return true
            if (lowerMime == "application/ogg" || lowerMime == "application/x-ogg") return true
        }
        val path = (uri.path ?: uri.toString()).lowercase()
        val audioExtensions = listOf(
            ".mp3", ".m4a", ".aac", ".flac", ".wav", ".ogg", ".oga", ".opus", ".mid", ".midi", ".wma"
        )
        return audioExtensions.any { path.endsWith(it) }
    }
}
