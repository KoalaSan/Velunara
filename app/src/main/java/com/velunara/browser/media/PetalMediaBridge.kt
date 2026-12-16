package com.velunara.browser.media

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import androidx.preference.PreferenceManager
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.browser.AlbumController
import com.velunara.browser.browser.VelunaraTabViewController
import org.mozilla.geckoview.MediaSession
import org.json.JSONObject

/**
 * VelunaraMediaBridge
 * Connects WebView HTML5 media elements (audio/video) with MediaSessionService and PiP mode.
 * Provides JavaScript injection to monitor play, pause, timeupdate, and fullscreen video state.
 */
class VelunaraMediaBridge(private val context: Context, var listener: MediaStateListener?) {

    companion object {
        private const val JS_INTERFACE_NAME = "VelunaraMediaInterface"

        const val MEDIA_JS_INJECTION =
            "(function() {" +
            "   try {" +
            "       Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });" +
            "       Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });" +
            "       window.addEventListener('visibilitychange', function(e) { e.stopImmediatePropagation(); }, true);" +
            "       document.addEventListener('visibilitychange', function(e) { e.stopImmediatePropagation(); }, true);" +
            "   } catch(e) {}" +
            "   if (window.velunaraMediaInjected) return;" +
            "   window.velunaraMediaInjected = true;" +
            "   function hookMediaElements() {" +
            "       var mediaEls = document.querySelectorAll('video, audio');" +
            "       for (var i = 0; i < mediaEls.length; i++) {" +
            "           var el = mediaEls[i];" +
            "           if (el.dataset.velunaraHooked) continue;" +
            "           el.dataset.velunaraHooked = 'true';" +
            "           el.addEventListener('play', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onMediaStateChanged(true, this.title || document.title, this.currentTime * 1000, (this.duration || 0) * 1000);" +
            "               }" +
            "           });" +
            "           el.addEventListener('playing', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onMediaStateChanged(true, this.title || document.title, this.currentTime * 1000, (this.duration || 0) * 1000);" +
            "               }" +
            "           });" +
            "           el.addEventListener('pause', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onMediaStateChanged(false, this.title || document.title, this.currentTime * 1000, (this.duration || 0) * 1000);" +
            "               }" +
            "           });" +
            "           el.addEventListener('ended', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onMediaStateChanged(false, this.title || document.title, this.currentTime * 1000, (this.duration || 0) * 1000);" +
            "               }" +
            "           });" +
            "           el.addEventListener('timeupdate', function() {" +
            "               if (!this.paused && window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onMediaProgress(this.currentTime * 1000, (this.duration || 0) * 1000);" +
            "               }" +
            "           });" +
            "           el.addEventListener('loadedmetadata', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onVideoDimensions(this.videoWidth || 0, this.videoHeight || 0);" +
            "               }" +
            "           });" +
            "           el.addEventListener('resize', function() {" +
            "               if (window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onVideoDimensions(this.videoWidth || 0, this.videoHeight || 0);" +
            "               }" +
            "           });" +
            "           if (el.videoWidth && el.videoHeight && window." + JS_INTERFACE_NAME + ") {" +
            "               window." + JS_INTERFACE_NAME + ".onVideoDimensions(el.videoWidth, el.videoHeight);" +
            "           }" +
            "           if (!el.paused && el.currentTime > 0 && !el.ended && window." + JS_INTERFACE_NAME + ") {" +
            "               window." + JS_INTERFACE_NAME + ".onMediaStateChanged(true, el.title || document.title, el.currentTime * 1000, (el.duration || 0) * 1000);" +
            "           }" +
            "       }" +
            "   }" +
            "   var observer = new MutationObserver(function() { hookMediaElements(); });" +
            "   observer.observe(document.documentElement || document.body, { childList: true, subtree: true });" +
            "   window.addEventListener('yt-navigate-finish', hookMediaElements);" +
            "   window.addEventListener('load', hookMediaElements);" +
            "   setInterval(function() {" +
            "       var vids = document.querySelectorAll('video');" +
            "       var anyPlaying = false;" +
            "       for (var j = 0; j < vids.length; j++) {" +
            "           if (!vids[j].paused && vids[j].currentTime > 0 && !vids[j].ended) {" +
            "               anyPlaying = true;" +
            "               if (vids[j].videoWidth && vids[j].videoHeight && window." + JS_INTERFACE_NAME + ") {" +
            "                   window." + JS_INTERFACE_NAME + ".onVideoDimensions(vids[j].videoWidth, vids[j].videoHeight);" +
            "               }" +
            "               break;" +
            "           }" +
            "       }" +
            "   }, 1500);" +
            "   hookMediaElements();" +
            "})();"

        // Checks if Auto-PiP on home gesture is enabled and attempts entering PiP mode.
        @JvmStatic
        fun enterPipIfSupported(activity: Activity?, customView: View?): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || activity == null) {
                return false
            }
            val sp = PreferenceManager.getDefaultSharedPreferences(activity)
            val autoPip = sp.getBoolean("sp_auto_pip", true)
            if (!autoPip) return false

            return try {
                if (activity is MainActivity) {
                    BrowserMediaDelegate.triggerSystemPipMode(activity)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    interface MediaStateListener {
        fun onMediaPlay(title: String?, positionMs: Long, durationMs: Long)
        fun onMediaPause(positionMs: Long, durationMs: Long)
        fun onMediaProgress(positionMs: Long, durationMs: Long)
        fun onMediaPlayingStateChanged(isPlaying: Boolean) {}
        fun onVideoDimensionsChanged(width: Int, height: Int) {}
        fun onSpeedChanged(speed: Float) {}
        fun onMuteChanged(muted: Boolean) {}
    }

    private var activeGeckoMediaSession: MediaSession? = null
    private var activeEngineMediaController: mozilla.components.concept.engine.mediasession.MediaSession.Controller? = null
    private var tabViewController: VelunaraTabViewController? = null
    private var lastKnownPositionSec = 0.0
    private var lastKnownDurationSec = 0.0
    private var isMutedState = false
    private val mediaPollHandler = Handler(Looper.getMainLooper())
    private var mediaPollActive = false
    private var lastPolledPlaying = false
    private var lastPolledPositionMs = 0L
    private var lastPolledDurationMs = 0L
    private var pollGeneration = 0L
    private var pollSequence = 0L
    private var pollInFlight = false

    // GeckoView does not expose a MediaSession for every site (notably some YouTube
    // player variants). Poll the DOM as a small fallback so the Android media
    // notification still represents the actual HTML media element.
    private val mediaPollRunnable = object : Runnable {
        override fun run() {
            if (!mediaPollActive) return
            if (activeEngineMediaController != null || activeGeckoMediaSession != null) {
                // Native MediaSession callbacks already supply state and progress.
                mediaPollHandler.postDelayed(this, 8000L)
                return
            }
            if (pollInFlight) return
            val controller = tabViewController ?: return
            val generation = pollGeneration
            val sequence = ++pollSequence
            pollInFlight = true
            val timeout = Runnable {
                if (mediaPollActive && generation == pollGeneration && sequence == pollSequence) {
                    pollInFlight = false
                    mediaPollHandler.postDelayed(this, 8000L)
                }
            }
            mediaPollHandler.postDelayed(timeout, 6000L)
            controller.evaluateJavascript(POLL_MEDIA_JS) { raw ->
                if (!mediaPollActive || generation != pollGeneration || sequence != pollSequence) return@evaluateJavascript
                mediaPollHandler.removeCallbacks(timeout)
                // Invalidate a late callback after its timeout before starting another request.
                if (!pollInFlight) return@evaluateJavascript
                pollInFlight = false
                handlePolledMedia(raw)
                mediaPollHandler.postDelayed(this, if (lastPolledPlaying) 1500L else 8000L)
            }
        }
    }

    private val POLL_MEDIA_JS = """
        (function() {
          try {
            var all = Array.from(document.querySelectorAll('video, audio'));
            var el = all.find(function(x) { return !x.paused && !x.ended; }) ||
                     all.find(function(x) { return x.currentTime > 0; });
            if (!el) return null;
            return JSON.stringify({
              playing: !el.paused && !el.ended,
              position: Math.round((el.currentTime || 0) * 1000),
              duration: isFinite(el.duration) ? Math.round((el.duration || 0) * 1000) : 0,
              title: (el.title || document.title || '').slice(0, 200)
            });
          } catch (e) { return null; }
        })()
    """.trimIndent()

    fun attachTabViewController(tabViewController: VelunaraTabViewController?) {
        this.tabViewController = tabViewController
    }

    fun startMediaPolling() {
        if (mediaPollActive) return
        pollGeneration++
        mediaPollActive = true
        mediaPollHandler.removeCallbacks(mediaPollRunnable)
        mediaPollHandler.post(mediaPollRunnable)
    }

    fun stopMediaPolling() {
        mediaPollActive = false
        pollGeneration++
        pollInFlight = false
        mediaPollHandler.removeCallbacksAndMessages(null)
        if (lastPolledPlaying) {
            listener?.onMediaPause(lastPolledPositionMs, lastPolledDurationMs)
        }
        lastPolledPlaying = false
        lastPolledPositionMs = 0L
        lastPolledDurationMs = 0L
    }

    private fun handlePolledMedia(rawResult: String?) {
        if (rawResult.isNullOrBlank() || rawResult == "null" || rawResult.startsWith("ERROR:")) {
            if (lastPolledPlaying) {
                lastPolledPlaying = false
                listener?.onMediaPause(lastPolledPositionMs, lastPolledDurationMs)
            }
            return
        }
        try {
            val json = JSONObject(rawResult)
            val playing = json.optBoolean("playing", false)
            val position = json.optLong("position", 0L).coerceAtLeast(0L)
            val duration = json.optLong("duration", 0L).coerceAtLeast(0L)
            val title = json.optString("title", "").takeIf { it.isNotBlank() }
            if (playing && !lastPolledPlaying) {
                listener?.onMediaPlay(title, position, duration)
            } else if (!playing && lastPolledPlaying) {
                listener?.onMediaPause(position, duration)
            } else if (playing) {
                listener?.onMediaProgress(position, duration)
            }
            lastPolledPlaying = playing
            lastPolledPositionMs = position
            lastPolledDurationMs = duration
        } catch (_: Throwable) {
            // A malformed page result must never affect browsing or the media service.
        }
    }

    fun evaluateJavascriptOnTab(js: String) {
        if (context is MainActivity) {
            context.evaluateJavascriptInActiveTab(js)
            return
        }
        if (tabViewController != null) {
            tabViewController?.evaluateJavascript(js, null)
        } else if (context is MainActivity) {
            val controller: AlbumController? = context.currentAlbumController
            if (controller is VelunaraTabViewController) {
                controller.evaluateJavascript(js, null)
            }
        }
    }

    fun setActiveGeckoMediaSession(session: MediaSession?) {
        this.activeGeckoMediaSession = session
    }

    fun getActiveGeckoMediaSession(): MediaSession? = activeGeckoMediaSession

    fun setActiveEngineMediaController(
        controller: mozilla.components.concept.engine.mediasession.MediaSession.Controller?
    ) {
        this.activeEngineMediaController = controller
    }

    fun getActiveEngineMediaController(): mozilla.components.concept.engine.mediasession.MediaSession.Controller? =
        activeEngineMediaController

    fun hasActiveMedia(): Boolean =
        activeGeckoMediaSession != null || activeEngineMediaController != null

    fun injectMediaHooks() {
        evaluateJavascriptOnTab(MEDIA_JS_INJECTION)
    }

    fun updatePositionState(positionSec: Double, durationSec: Double) {
        this.lastKnownPositionSec = positionSec
        this.lastKnownDurationSec = durationSec
    }

    fun playMedia() {
        if (activeGeckoMediaSession != null) {
            try {
                activeGeckoMediaSession?.play()
                return
            } catch (_: Exception) {}
        }
        if (activeEngineMediaController != null) {
            try {
                activeEngineMediaController?.play()
                return
            } catch (_: Exception) {}
        }
        evaluateJavascriptOnTab(
            "(function() {" +
            "   var vids = document.querySelectorAll('video');" +
            "   if (vids.length === 0) vids = document.querySelectorAll('audio');" +
            "   for (var i = 0; i < vids.length; i++) {" +
            "       try { vids[i].play(); } catch(e) {}" +
            "   }" +
            "})();"
        )
    }

    fun pauseMedia() {
        if (activeGeckoMediaSession != null) {
            try {
                activeGeckoMediaSession?.pause()
                return
            } catch (_: Exception) {}
        }
        if (activeEngineMediaController != null) {
            try {
                activeEngineMediaController?.pause()
                return
            } catch (_: Exception) {}
        }
        evaluateJavascriptOnTab(
            "(function() {" +
            "   var vids = document.querySelectorAll('video, audio');" +
            "   for (var i = 0; i < vids.length; i++) {" +
            "       try { vids[i].pause(); } catch(e) {}" +
            "   }" +
            "})();"
        )
    }

    fun changeSpeed(speed: Float) {
        val js = "(function() {" +
                "   var vids = document.querySelectorAll('video, audio');" +
                "   for (var i = 0; i < vids.length; i++) {" +
                "       try { vids[i].playbackRate = $speed; } catch(e) {}" +
                "   }" +
                "})();"
        evaluateJavascriptOnTab(js)
    }

    fun setVideoAspectRatio(mode: String) {
        val js = "(function() {" +
                "   var vids = document.querySelectorAll('video');" +
                "   var mode = '$mode';" +
                "   for (var i = 0; i < vids.length; i++) {" +
                "       var v = vids[i];" +
                "       try {" +
                "           if (mode === 'FIT') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.width = '100%';" +
                "               v.style.height = '100%';" +
                "               v.style.aspectRatio = '';" +
                "           } else if (mode === 'ZOOM') {" +
                "               v.style.objectFit = 'cover';" +
                "               v.style.width = '100%';" +
                "               v.style.height = '100%';" +
                "               v.style.aspectRatio = '';" +
                "           } else if (mode === 'STRETCH') {" +
                "               v.style.objectFit = 'fill';" +
                "               v.style.width = '100%';" +
                "               v.style.height = '100%';" +
                "               v.style.aspectRatio = '';" +
                "           } else if (mode === '16:9' || mode === 'WIDE_16_9') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.aspectRatio = '16/9';" +
                "           } else if (mode === '4:3' || mode === 'CLASSIC_4_3') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.aspectRatio = '4/3';" +
                "           } else if (mode === '1:1' || mode === 'SQUARE_1_1') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.aspectRatio = '1/1';" +
                "           } else if (mode === '9:16' || mode === 'VERTICAL_9_16') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.aspectRatio = '9/16';" +
                "           } else if (mode === '21:9' || mode === 'CINEMA_21_9') {" +
                "               v.style.objectFit = 'contain';" +
                "               v.style.aspectRatio = '21/9';" +
                "           }" +
                "       } catch(e) {}" +
                "   }" +
                "})();"
        evaluateJavascriptOnTab(js)
    }

    fun isMuted(): Boolean = isMutedState

    fun setMuted(muted: Boolean) {
        if (isMutedState == muted) return
        toggleMute()
    }

    fun toggleMute() {
        isMutedState = !isMutedState
        if (activeGeckoMediaSession != null) {
            try {
                activeGeckoMediaSession?.muteAudio(isMutedState)
                return
            } catch (_: Exception) {}
        }
        if (activeEngineMediaController != null) {
            try {
                activeEngineMediaController?.muteAudio(isMutedState)
                return
            } catch (_: Exception) {}
        }
        evaluateJavascriptOnTab(
            "(function() {" +
            "   var vids = document.querySelectorAll('video, audio');" +
            "   for (var i = 0; i < vids.length; i++) {" +
            "       try { vids[i].muted = !vids[i].muted; } catch(e) {}" +
            "   }" +
            "})();"
        )
    }

    fun skip(deltaSeconds: Int) {
        if (activeGeckoMediaSession != null) {
            try {
                var target = Math.max(0.0, lastKnownPositionSec + deltaSeconds)
                if (lastKnownDurationSec > 0.0) {
                    target = Math.min(lastKnownDurationSec, target)
                }
                activeGeckoMediaSession?.seekTo(target, false)
                lastKnownPositionSec = target
                return
            } catch (_: Exception) {}
        }
        if (activeEngineMediaController != null) {
            try {
                var target = Math.max(0.0, lastKnownPositionSec + deltaSeconds)
                if (lastKnownDurationSec > 0.0) target = Math.min(lastKnownDurationSec, target)
                activeEngineMediaController?.seekTo(target, false)
                lastKnownPositionSec = target
                return
            } catch (_: Exception) {}
        }
        val skipJs = "(function() {" +
                "   var vids = document.querySelectorAll('video');" +
                "   if (vids.length === 0) vids = document.querySelectorAll('audio');" +
                "   var target = null;" +
                "   for (var i = 0; i < vids.length; i++) {" +
                "       if (!vids[i].paused && vids[i].currentTime > 0) { target = vids[i]; break; }" +
                "   }" +
                "   if (!target && vids.length > 0) target = vids[0];" +
                "   if (target) {" +
                "       try {" +
                "           target.currentTime = Math.max(0, Math.min(target.duration || 1e9, target.currentTime + ($deltaSeconds)));" +
                "       } catch(e) {}" +
                "   }" +
                "})();"
        evaluateJavascriptOnTab(skipJs)
    }

    fun seekMediaTo(positionMs: Long) {
        if (activeGeckoMediaSession != null) {
            try {
                val target = positionMs / 1000.0
                activeGeckoMediaSession?.seekTo(target, false)
                lastKnownPositionSec = target
                return
            } catch (_: Exception) {}
        }
        if (activeEngineMediaController != null) {
            try {
                val target = positionMs / 1000.0
                activeEngineMediaController?.seekTo(target, false)
                lastKnownPositionSec = target
                return
            } catch (_: Exception) {}
        }
        val seconds = positionMs / 1000.0
        val seekJs = "(function() {" +
                "   var vids = document.querySelectorAll('video');" +
                "   if (vids.length === 0) vids = document.querySelectorAll('audio');" +
                "   var target = null;" +
                "   for (var i = 0; i < vids.length; i++) {" +
                "       if (!vids[i].paused && vids[i].currentTime > 0) { target = vids[i]; break; }" +
                "   }" +
                "   if (!target && vids.length > 0) target = vids[0];" +
                "   if (target) {" +
                "       try {" +
                "           target.currentTime = $seconds;" +
                "       } catch(e) {}" +
                "   }" +
                "})();"
        evaluateJavascriptOnTab(seekJs)
    }

    private inner class MediaJsInterface {
        @JavascriptInterface
        fun triggerPip() {
            if (context is Activity) {
                context.runOnUiThread {
                    enterPipIfSupported(context, tabViewController?.albumView)
                }
            }
        }

        @JavascriptInterface
        fun onMediaStateChanged(isPlaying: Boolean, title: String?, positionMs: Double, durationMs: Double) {
            listener?.let { l ->
                l.onMediaPlayingStateChanged(isPlaying)
                if (isPlaying) {
                    l.onMediaPlay(title, positionMs.toLong(), durationMs.toLong())
                } else {
                    l.onMediaPause(positionMs.toLong(), durationMs.toLong())
                }
            }
        }

        @JavascriptInterface
        fun onMediaProgress(positionMs: Double, durationMs: Double) {
            listener?.onMediaProgress(positionMs.toLong(), durationMs.toLong())
        }

        @JavascriptInterface
        fun onVideoDimensions(width: Int, height: Int) {
            if (context is Activity) {
                context.runOnUiThread {
                    listener?.onVideoDimensionsChanged(width, height)
                }
            }
        }
    }
}
