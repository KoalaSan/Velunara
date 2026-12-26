package com.velunara.browser.media

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.preference.PreferenceManager
import com.velunara.browser.browser.AlbumController
import com.velunara.browser.browser.VelunaraTabViewController
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.ui.theme.defaultPaletteId
import com.velunara.browser.ui.theme.isDynamicColorSupported
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * VelunaraVideoPlayerOverlayBridge
 * Attaches VelunaraVideoPlayerOverlay directly over any video view (such as WebChromeClient customView)
 * and synchronizes state bidirectionally with VelunaraMediaBridge.
 *
 * NOTE: Does NOT attach on YouTube or any embedded YouTube video player.
 */
class VelunaraVideoPlayerOverlayBridge(
    private val activity: Activity,
    private val controller: AlbumController?,
    private val onClose: () -> Unit,
) : VelunaraMediaBridge.MediaStateListener {

    private val mediaBridge: VelunaraMediaBridge?
        get() = (controller as? VelunaraTabViewController)?.getMediaBridge()
            ?: (activity as? com.velunara.browser.activity.MainActivity)?.activeMediaBridge

    private var composeView: ComposeView? = null
    private var previousListener: VelunaraMediaBridge.MediaStateListener? = null

    // Reactive states observed by VelunaraVideoPlayerOverlay
    var isPlaying by mutableStateOf(true)
    var title by mutableStateOf(controller?.title ?: "Web Video")
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var playbackSpeed by mutableFloatStateOf(1.0f)

    companion object {
        @JvmStatic
        fun isYouTubeVideo(controller: AlbumController?, targetView: View?): Boolean {
            val webUrl = controller?.url?.lowercase() ?: ""
            if (BrowserMediaDelegate.isYouTubeUrl(webUrl)) {
                return true
            }
            // Check view class / hierarchy for YouTube embedded players
            if (targetView != null) {
                val className = targetView.javaClass.name.lowercase()
                if (className.contains("youtube") || className.contains("ytp")) {
                    return true
                }
            }
            return false
        }

        // Launches the standalone Velunara Video/Audio Player (ExoPlayer + VelunaraVideoPlayerOverlay) or enters floating Picture-in-Picture directly if [startInPip] is true.
        @JvmStatic
        @JvmOverloads
        fun launchPreviewPlayer(
            context: Context,
            mediaUrl: String,
            title: String? = null,
            mimeType: String? = null,
            startInPip: Boolean = false
        ) {
            val cleanMime = when {
                !mimeType.isNullOrBlank() -> mimeType
                mediaUrl.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
                mediaUrl.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
                mediaUrl.contains(".mp3", ignoreCase = true) -> "audio/mpeg"
                mediaUrl.contains(".m4a", ignoreCase = true) -> "audio/mp4"
                else -> "video/mp4"
            }
            val intent = Intent(context, com.velunara.browser.activity.MediaPlayerActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                setDataAndType(android.net.Uri.parse(mediaUrl), cleanMime)
                if (!title.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TITLE, title)
                }
                if (startInPip) {
                    putExtra(com.velunara.browser.activity.MediaPlayerActivity.EXTRA_START_IN_PIP, true)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
            }
            context.startActivity(intent)
        }
    }

    fun attachOverlay(container: ViewGroup, targetView: View?): View? {
        detachOverlay()

        // Respect Native Video Player setting (sp_native_video_player).
        // If disabled, user prefers the website's own player/controls smoothly.
        val sp = PreferenceManager.getDefaultSharedPreferences(activity)
        val nativePlayerEnabled = sp.getBoolean("sp_native_video_player", false)
        if (!nativePlayerEnabled) {
            return null
        }

        // If the video is on YouTube or is an embedded YouTube video, bypass overlay
        if (isYouTubeVideo(controller, targetView)) {
            return null
        }

        // Hook into mediaBridge
        mediaBridge?.let { bridge ->
            previousListener = bridge.listener
            bridge.listener = this
            bridge.injectMediaHooks()
        }

        val cv = ComposeView(activity).apply {
            (activity as? LifecycleOwner)?.let { setViewTreeLifecycleOwner(it) }
            (activity as? ViewModelStoreOwner)?.let { setViewTreeViewModelStoreOwner(it) }
            (activity as? SavedStateRegistryOwner)?.let { setViewTreeSavedStateRegistryOwner(it) }
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent {
                val hostView = this
                val fontState = com.velunara.browser.ui.theme.rememberFontState()
                val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                val paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
                val isAmoled = sp.getBoolean("sp_amoled", false)
                val dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)

                val colorStyle = androidx.compose.runtime.remember(styleName) {
                    try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }
                }

                androidx.compose.runtime.CompositionLocalProvider(
                    com.velunara.browser.ui.glass.LocalVelunaraGlassSource provides (targetView ?: hostView)
                ) {
                    VelunaraExpressiveTheme(
                        dynamicColor = dynamicColor,
                        useAmoled = isAmoled,
                        fontState = fontState,
                        colorStyle = colorStyle,
                        paletteId = paletteId,
                    ) {
                    // Continuous position ticker loop while playing so timeline & timers never freeze
                    LaunchedEffect(isPlaying, playbackSpeed) {
                        var lastTick = android.os.SystemClock.elapsedRealtime()
                        while (isActive && isPlaying) {
                            delay(200)
                            val now = android.os.SystemClock.elapsedRealtime()
                            val deltaMs = ((now - lastTick) * playbackSpeed).toLong()
                            lastTick = now
                            if (durationMs > 0L) {
                                positionMs = (positionMs + deltaMs).coerceIn(0L, durationMs)
                            } else {
                                positionMs += deltaMs
                            }
                        }
                    }

                    VelunaraVideoPlayerOverlay(
                        title = title,
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        playbackSpeed = playbackSpeed,
                        onPlayPauseToggle = {
                            val mb = mediaBridge
                            if (isPlaying) {
                                mb?.pauseMedia()
                                isPlaying = false
                            } else {
                                mb?.playMedia()
                                isPlaying = true
                            }
                        },
                        onSeek = { targetMs ->
                            positionMs = targetMs
                            mediaBridge?.seekMediaTo(targetMs)
                        },
                        onFastForward = {
                            mediaBridge?.skip(10)
                            positionMs = (positionMs + 10000L).coerceAtMost(if (durationMs > 0) durationMs else Long.MAX_VALUE)
                        },
                        onRewind = {
                            mediaBridge?.skip(-10)
                            positionMs = (positionMs - 10000L).coerceAtLeast(0L)
                        },
                        onSpeedChange = { speed ->
                            playbackSpeed = speed
                            mediaBridge?.changeSpeed(speed)
                        },
                        onAspectRatioToggle = { mode ->
                            mediaBridge?.setVideoAspectRatio(mode)
                        },
                        onPipClick = {
                            BrowserMediaDelegate.triggerSystemPipMode(activity as com.velunara.browser.activity.MainActivity)
                        },
                        onCloseFullscreen = {
                            onClose()
                        },
                        videoUrl = controller?.url,
                        onCastClick = {
                            val act = activity as? com.velunara.browser.activity.MainActivity
                            val currentTab = controller ?: act?.currentAlbumController
                            val pageUrl = currentTab?.url ?: ""
                            // 1. Try to find sniffed media stream for current page (HLS, MP4, WebM)
                            val sniffedMedia = com.velunara.browser.media.sniffer.VelunaraMediaSniffer.interceptor.playableMedia.value
                                .firstOrNull { it.type != com.velunara.browser.media.sniffer.MediaInterceptor.MediaType.AUDIO }
                                ?: com.velunara.browser.media.sniffer.VelunaraMediaSniffer.interceptor.detectedMedia.value
                                    .lastOrNull { it.type != com.velunara.browser.media.sniffer.MediaInterceptor.MediaType.AUDIO }

                            val streamCandidate = sniffedMedia?.url

                            // 2. Query DOM for HTML5 <video> src or currentSrc
                            val queryScript = "(function() { var v = document.querySelector('video'); return v ? (v.currentSrc || v.src || '') : ''; })()"
                            if (act != null) {
                                act.evaluateJavascriptInActiveTab(queryScript) { domSrc ->
                                    val finalUrl = when {
                                        !domSrc.isNullOrBlank() && !domSrc.startsWith("blob:") && !domSrc.startsWith("ERROR:") -> domSrc
                                        !streamCandidate.isNullOrBlank() -> streamCandidate
                                        else -> pageUrl
                                    }
                                    VelunaraCastManager.castMedia(activity, finalUrl, title)
                                }
                            } else when (currentTab) {
                                is VelunaraTabViewController -> {
                                    currentTab.evaluateJavascript(queryScript) { domSrc ->
                                        val finalUrl = when {
                                            !domSrc.isNullOrBlank() && !domSrc.startsWith("blob:") && !domSrc.startsWith("ERROR:") -> domSrc
                                            !streamCandidate.isNullOrBlank() -> streamCandidate
                                            else -> pageUrl
                                        }
                                        VelunaraCastManager.castMedia(activity, finalUrl, title)
                                    }
                                }
                                else -> {
                                    val finalUrl = streamCandidate ?: pageUrl
                                    VelunaraCastManager.castMedia(activity, finalUrl, title)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        )
        container.addView(cv, lp)
        composeView = cv
        return cv
    }

    fun setOverlayVisible(visible: Boolean) {
        composeView?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun detachOverlay() {
        // Restore previous listener if any
        mediaBridge?.let { bridge ->
            if (bridge.listener == this) {
                bridge.listener = previousListener
            }
        }
        previousListener = null

        composeView?.let { cv ->
            (cv.parent as? ViewGroup)?.removeView(cv)
        }
        composeView = null

        // Ensure activity window screenBrightness is restored to system default
        try {
            val lp = activity.window.attributes
            lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            activity.window.attributes = lp
        } catch (ignored: Exception) {}
    }

    // MediaStateListener callbacks
    override fun onMediaPlay(mediaTitle: String?, posMs: Long, durMs: Long) {
        previousListener?.onMediaPlay(mediaTitle, posMs, durMs)
        activity.runOnUiThread {
            isPlaying = true
            if (!mediaTitle.isNullOrEmpty()) title = mediaTitle
            if (posMs >= 0) positionMs = posMs
            if (durMs > 0) durationMs = durMs
        }
    }

    override fun onMediaPause(posMs: Long, durMs: Long) {
        previousListener?.onMediaPause(posMs, durMs)
        activity.runOnUiThread {
            isPlaying = false
            if (posMs >= 0) positionMs = posMs
            if (durMs > 0) durationMs = durMs
        }
    }

    override fun onMediaProgress(posMs: Long, durMs: Long) {
        previousListener?.onMediaProgress(posMs, durMs)
        activity.runOnUiThread {
            if (posMs >= 0) positionMs = posMs
            if (durMs > 0) durationMs = durMs
        }
    }

    override fun onMediaPlayingStateChanged(playing: Boolean) {
        previousListener?.onMediaPlayingStateChanged(playing)
        activity.runOnUiThread {
            isPlaying = playing
        }
    }

    override fun onSpeedChanged(speed: Float) {
        previousListener?.onSpeedChanged(speed)
        activity.runOnUiThread {
            playbackSpeed = speed
        }
    }

    override fun onVideoDimensionsChanged(width: Int, height: Int) {
        previousListener?.onVideoDimensionsChanged(width, height)
    }

    override fun onMuteChanged(muted: Boolean) {
        previousListener?.onMuteChanged(muted)
    }
}
