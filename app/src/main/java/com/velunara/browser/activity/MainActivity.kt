package com.velunara.browser.activity

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.VideoView
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.velunara.browser.R
import com.velunara.browser.account.sync.VelunaraFolderSync
import com.velunara.browser.browser.AlbumController
import com.velunara.browser.browser.BrowserController
import com.velunara.browser.browser.VelunaraBrowserFeatures
import com.velunara.browser.browser.VelunaraSessionRestoreManager
import com.velunara.browser.browser.VelunaraTabSurface
import com.velunara.browser.browser.VelunaraTabViewController
import com.velunara.browser.browser.viewmodel.VelunaraBrowserViewModel
import com.velunara.browser.compose.VelunaraRootApp
import com.velunara.browser.compose.composable.VelunaraRefreshBarState
import com.velunara.browser.compose.settings.SettingsCategory
import com.velunara.browser.database.Record
import com.velunara.browser.extensions.VelunaraBuiltInExtensionManager
import com.velunara.browser.extensions.VelunaraExtensionManager
import com.velunara.browser.media.BrowserMediaDelegate
import com.velunara.browser.media.VelunaraMediaBridge
import com.velunara.browser.media.VelunaraMediaSessionService
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.view.RecordListAdapter
import dagger.hilt.android.AndroidEntryPoint

/**
 * MainActivity
 * The modern, lightweight 100% Jetpack Compose Entry Point for Velunara Browser.
 *
 * Fully replaces the legacy 8,560-line BrowserActivity. All UI rendering,
 * window insets, Material 3 Expressive theme tokens, and Liquid Glass composition
 * run entirely in Jetpack Compose, while Mozilla's [BrowserStore], [GeckoView],
 * and [VelunaraBrowserFeatures] power engine features, prompts, and site permissions.
 *
 * Implements [BrowserController] and provides legacy delegation stubs to ensure
 * smooth compatibility across all remaining delegates without needing BrowserActivity.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity(), BrowserController {

    val viewModel: VelunaraBrowserViewModel by viewModels()
    var browserFeatures: VelunaraBrowserFeatures? = null

    // Compatibility fields accessed by subsystem delegates
    val activity: Activity get() = this
    val context: Context get() = this
    val sp: android.content.SharedPreferences by lazy {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
    }
    var currentAlbumController: AlbumController? = null
    var currentVideoWidth: Int = 0
    var currentVideoHeight: Int = 0
    var isMediaPlaying: Boolean = false
    var isOverlayScreenShowing: Boolean = false
    var isCustomFullscreenState: Boolean = false
    var isDecorOverlayShowing: Boolean = false
    var isVelunaraHomeSurfaceShowing: Boolean = false
    private var pillMorphAnimator: android.animation.ValueAnimator? = null

    fun isBarAnimationRunning(): Boolean = pillMorphAnimator?.isStarted == true
    fun isAddressBarCollapsed(): Boolean = com.velunara.browser.ui.components.BarCollapseState.isCollapsed
    var pendingOverlayBackAction: Runnable? = null
    var mediaService: VelunaraMediaSessionService? = null
    val activeMediaBridge: VelunaraMediaBridge? = null
    val refreshState: VelunaraRefreshBarState = VelunaraRefreshBarState()
    var tab_container: LinearLayout? = null
    var fullscreenHolder: FrameLayout? = null
    var customView: View? = null
    var videoView: VideoView? = null
    var bottom_navigation: BottomNavigationView? = null
    var fab_menu: FloatingActionButton? = null
    var contentOffsetApplied: Float = 0f
    var contentPaddingAnimator: androidx.dynamicanimation.animation.SpringAnimation? = null
    var overViewTab: String? = null
    var filter: Boolean = false
    var filterBy: Long = 0L
    var newIcon: Long = 0L
    var mFilePathCallback: ValueCallback<Array<Uri>>? = null
    var filePathCallback: ValueCallback<Array<Uri>>? = null
    var dialogOverview: androidx.appcompat.app.AlertDialog? = null
    var search_input: TextInputEditText? = null
    private var singleTabViewController: VelunaraTabViewController? = null

    private val prefChangeListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "sp_immersive_fullscreen" -> {
                runOnUiThread { applyImmersiveFullscreen() }
            }
            com.velunara.browser.unit.VelunaraHighRefreshRateManager.PREF_HIGH_REFRESH_RATE -> {
                runOnUiThread { com.velunara.browser.unit.VelunaraHighRefreshRateManager.applyHighRefreshRate(this) }
            }
            "sp_app_lock_enabled" -> {
                // Keep the current active session unlocked while configuring App Lock; lock applies next background/cold start.
                if (sp.getBoolean("sp_app_lock_enabled", false)) {
                    isSessionUnlockedForAppLock = true
                }
            }
        }
    }

    private var isSessionUnlockedForAppLock: Boolean = false
    private var stoppedForAppLock: Boolean = false
    private var pendingIncomingIntent: Intent? = null

    private fun isAppLockConfiguredAndEnabled(): Boolean =
        com.velunara.browser.compose.security.VelunaraAppLockBridge.isAppLockConfiguredAndEnabled(this)

    private fun flushPendingIncomingIntent() {
        if (com.velunara.browser.compose.splash.VelunaraSplashState.splashActive.value) return
        val pending = pendingIncomingIntent ?: return
        pendingIncomingIntent = null
        handleIncomingIntent(pending)
    }

    private fun maybeShowAppLockOnForeground() {
        if (isFinishing || isDestroyed) return
        if (com.velunara.browser.compose.splash.VelunaraSplashState.splashActive.value) return
        if (isSessionUnlockedForAppLock) {
            flushPendingIncomingIntent()
            return
        }
        if (com.velunara.browser.compose.security.VelunaraAppLockBridge.consumeTransientHandoffUnlock()) {
            isSessionUnlockedForAppLock = true
            stoppedForAppLock = false
            flushPendingIncomingIntent()
            return
        }
        if (!isAppLockConfiguredAndEnabled()) {
            isSessionUnlockedForAppLock = true
            flushPendingIncomingIntent()
            return
        }
        if (com.velunara.browser.compose.security.VelunaraAppLockBridge.isLockOverlayShowing) return
        com.velunara.browser.compose.security.VelunaraAppLockBridge.showLockOverlay(
            activity = this,
            onUnlocked = {
                isSessionUnlockedForAppLock = true
                stoppedForAppLock = false
                flushPendingIncomingIntent()
            },
            onCancel = {
                moveTaskToBack(true)
            }
        )
    }

    fun applyImmersiveFullscreen() {
        val immersive = isCustomFullscreenState || sp.getBoolean("sp_immersive_fullscreen", false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }


    companion object {
        const val INPUT_FILE_REQUEST_CODE = 1

        @Deprecated("Use VelunaraApplication.getAppContext() directly")
        @JvmStatic
        fun getAppContext(): Context? = com.velunara.browser.VelunaraApplication.getAppContext()

        @JvmStatic
        fun isExternalOrWidgetLaunch(intent: Intent?): Boolean = false

        @JvmStatic
        fun shouldSkipLaunchSplash(intent: Intent?): Boolean = false
    }

    private var splashExitHandled = false

    private fun triggerLaunchRippleOnce() {
        if (isFinishing || isDestroyed) return
        if (!com.velunara.browser.compose.splash.VelunaraSplashState.hasTriggeredLaunchRippleThisSession) {
            com.velunara.browser.compose.splash.VelunaraSplashState.hasTriggeredLaunchRippleThisSession = true
            com.velunara.browser.ui.layout.LiquidRippleEffect.trigger(window.decorView)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        com.velunara.browser.ui.glass.GlassPrefs.init(this)
        com.velunara.browser.motion.VelunaraJankTracker.attach(this)
        val playQuantumSplash = com.velunara.browser.compose.splash.VelunaraSplashState.shouldPlayLaunchSplash(sp)
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { provider ->
            splashExitHandled = true
            try {
                provider.view.isClickable = false
                provider.view.isFocusable = false
                if (playQuantumSplash) {
                    // Dissolve the system splash right away into VelunaraSplashOverlay beneath it.
                    provider.view.animate().alpha(0f).setDuration(180L)
                        .withEndAction { runCatching { provider.remove() } }
                        .start()
                } else {
                    // Intro style: let the animated icon finish its run, then fade out normally.
                    val remaining = (provider.iconAnimationStartMillis + provider.iconAnimationDurationMillis -
                        System.currentTimeMillis()).coerceIn(0L, 1000L)
                    provider.view.postDelayed({
                        try {
                            provider.view.animate().alpha(0f).setDuration(180L)
                                .withEndAction {
                                    runCatching { provider.remove() }
                                    com.velunara.browser.compose.splash.VelunaraSplashState.hasShownThisSession = true
                                    triggerLaunchRippleOnce()
                                }
                                .start()
                        } catch (_: Throwable) {
                            runCatching { provider.remove() }
                            com.velunara.browser.compose.splash.VelunaraSplashState.hasShownThisSession = true
                            triggerLaunchRippleOnce()
                        }
                    }, remaining)
                }
            } catch (_: Throwable) {
                runCatching { provider.remove() }
                if (!playQuantumSplash) {
                    com.velunara.browser.compose.splash.VelunaraSplashState.hasShownThisSession = true
                    triggerLaunchRippleOnce()
                }
            }
        }
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            com.velunara.browser.feedback.VelunaraFeedbackManager.recordLaunch(sp)
        }
        com.velunara.browser.browser.VelunaraTabMetadataStore.preload(this)
        // Keep the next cold-start splash in sync with the selected app icon (Android 13+; no-op elsewhere).
        com.velunara.browser.appicon.VelunaraAppIcons.syncSplashTheme(this)
        com.velunara.browser.unit.VelunaraHighRefreshRateManager.applyHighRefreshRate(this)
        com.velunara.browser.engine.gecko.VelunaraFileUploadMiddleware.attachActivity(this)
        enableEdgeToEdge()
        applyImmersiveFullscreen()
        sp.registerOnSharedPreferenceChangeListener(prefChangeListener)

        // Restore tabs from the saved session. This must NOT be gated on savedInstanceState == null:
        // after Android kills the process the activity is recreated WITH a saved state but with an
        // empty BrowserStore, and skipping the restore there opened a blank tab (and let AutoSave
        // overwrite the stored session). restoreSession() is a cheap no-op when the process is
        // alive and the store already holds tabs (rotation, theme change, etc.).
        run {
            val clearQuit = sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
            if (clearQuit && !com.velunara.browser.unit.VelunaraBrowserUtils.isLiveSessionActive() &&
                sp.getBoolean(com.velunara.browser.unit.VelunaraBrowserUtils.PREF_CLEAR_EXIT_DIRTY, false)
            ) {
                // Process was swiped from Recents/killed before clean exit cleanup ran; purge before restore.
                com.velunara.browser.unit.VelunaraBrowserUtils.performClearOnExitInternal(applicationContext)
            }
            sp.edit().putBoolean(com.velunara.browser.unit.VelunaraBrowserUtils.PREF_CLEAR_EXIT_DIRTY, true).apply()

            val restored = com.velunara.browser.browser.VelunaraSessionRestoreManager.restoreSession(this)
            val store = com.velunara.browser.engine.gecko.VelunaraEngineStore.getStore(this)
            if (!restored && store.state.tabs.isEmpty()) {
                val action = intent?.action
                val canActImmediately = isSessionUnlockedForAppLock || !isAppLockConfiguredAndEnabled()
                val willOpenTab = canActImmediately && (
                    action == com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_NEW_TAB ||
                        action == com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO
                    )
                if (willOpenTab) {
                    viewModel.openNewTab(
                        "about:home",
                        selectTab = true,
                        private = action == com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO
                    )
                    intent?.action = Intent.ACTION_MAIN
                } else {
                    viewModel.openNewTab("about:home", selectTab = true)
                }
            }
        }

        viewModel.onBeforeTabSwitcherOpen = { captureVisibleTabThumbnail() }

        setContent {
            VelunaraExpressiveTheme {
                VelunaraRootApp(viewModel = viewModel)
            }
        }

        if (com.velunara.browser.compose.splash.VelunaraSplashState.shouldPlayLaunchSplash(sp)) {
            com.velunara.browser.compose.splash.VelunaraSplashOverlay.show(this) {
                triggerLaunchRippleOnce()
                maybeShowAppLockOnForeground()
            }
        } else {
            window.decorView.post { maybeShowAppLockOnForeground() }
            if (!com.velunara.browser.compose.splash.VelunaraSplashState.hasTriggeredLaunchRippleThisSession) {
                androidx.core.view.OneShotPreDrawListener.add(window.decorView) {
                    window.decorView.postDelayed({
                        if (!splashExitHandled) {
                            com.velunara.browser.compose.splash.VelunaraSplashState.hasShownThisSession = true
                            triggerLaunchRippleOnce()
                        }
                    }, 450L)
                }
            }
        }

        // Allow the first browser frame to render before attaching optional engine features.
        // These initializers can trigger Gecko extension scans and service/store setup.
        val launchIntent = intent
        val launchHandled = newIntentReceived
        window.decorView.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            VelunaraExtensionManager.attach(applicationContext)
            VelunaraBuiltInExtensionManager.installAll(applicationContext)
            VelunaraFolderSync.onAppStart(this)
            browserFeatures = VelunaraBrowserFeatures(this).also { it.start() }
            if (!newIntentReceived && !launchHandled) {
                handleIncomingIntent(launchIntent)
            }
            com.velunara.browser.unit.VelunaraUpdateUtils.checkForUpdates(this, isLaunchCheck = true)
        }, 250L)

        // Check Play Store + GitHub stars engagement cadence only after splash, ripple, welcome,
        // and external link checks settle.
        window.decorView.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            val splashActiveNow = com.velunara.browser.compose.splash.VelunaraSplashState.splashActive.value
            val welcomeShown = sp.getBoolean("sp_welcome_shown", false)
            val appLockEnabled = sp.getBoolean("sp_app_lock_enabled", false)
            val isExternalViewIntent = intent?.action == Intent.ACTION_VIEW
            if (!splashActiveNow && welcomeShown && !appLockEnabled && !isExternalViewIntent &&
                com.velunara.browser.feedback.VelunaraFeedbackManager.shouldAutoPrompt(sp)
            ) {
                com.velunara.browser.feedback.VelunaraFeedbackManager.openPromptSheet(autoPrompt = true)
            }
        }, 2600L)
    }

    override fun onStart() {
        super.onStart()
        if (stoppedForAppLock) {
            stoppedForAppLock = false
            maybeShowAppLockOnForeground()
        }
    }

    override fun onStop() {
        super.onStop()
        com.velunara.browser.motion.VelunaraJankTracker.clearRollingWindow()
        if (!isChangingConfigurations &&
            !isFinishing &&
            !com.velunara.browser.security.BiometricLockManager.isPromptActive &&
            mFilePathCallback == null &&
            filePathCallback == null &&
            isAppLockConfiguredAndEnabled()
        ) {
            isSessionUnlockedForAppLock = false
            stoppedForAppLock = true
        }
        com.velunara.browser.appicon.VelunaraAppIcons.applyPendingIfNeeded(applicationContext, activity = this)
        window.decorView.removeCallbacks(suspendSweep)
        com.velunara.browser.account.sync.VelunaraFolderSync.onAppBackground(this)
        val sp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
        val clearQuit = sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
        if (isFinishing && clearQuit) {
            com.velunara.browser.unit.VelunaraBrowserUtils.clearOnExit(this, waitForCompletion = true)
        } else {
            // Snapshot session BEFORE triggering async tab suspension so live engine states aren't mid-teardown.
            com.velunara.browser.browser.VelunaraSessionRestoreManager.saveSession(this, isStopping = true)
            try { com.velunara.browser.engine.gecko.VelunaraTabSuspender.sweepIdleTabs(applicationContext) } catch (_: Throwable) {}
        }
        try {
            // Drop sidecar metadata of tabs that are gone (keeping recently-closed ids for undo).
            val st = com.velunara.browser.engine.gecko.VelunaraEngineStore.getStore(this).state
            if (st.restoreComplete) {
                com.velunara.browser.unit.VelunaraRecentlyClosedManager.init(applicationContext)
                com.velunara.browser.browser.VelunaraTabMetadataStore.pruneKeeping(
                    applicationContext, st.tabs.map { it.id },
                    com.velunara.browser.unit.VelunaraRecentlyClosedManager.getRecentlyClosedTabs().map { it.id }
                )
            }
        } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        pendingIncomingIntent = null
        super.onDestroy()
        sp.unregisterOnSharedPreferenceChangeListener(prefChangeListener)
        com.velunara.browser.engine.gecko.VelunaraFileUploadMiddleware.detachActivity(this)
        BrowserMediaDelegate.unregisterPipReceiver(this)
        try {
            singleTabViewController?.release()
        } catch (_: Throwable) {}
        singleTabViewController = null
        browserFeatures?.stop()
        browserFeatures = null
    }

    // Memory Saver: periodic store-driven sweep of idle background tabs while the app is visible.
    private val suspendSweep = object : Runnable {
        override fun run() {
            try { com.velunara.browser.engine.gecko.VelunaraTabSuspender.sweepIdleTabs(applicationContext) } catch (_: Throwable) {}
            window?.decorView?.postDelayed(this, 60_000L)
        }
    }

    override fun onResume() {
        super.onResume()
        window.decorView.removeCallbacks(suspendSweep)
        window.decorView.postDelayed(suspendSweep, 60_000L)
        // Scheduled auto-archive (setting, off by default): stale tabs go to Recently Closed.
        window.decorView.postDelayed({ try { viewModel.archiveStaleTabs() } catch (_: Throwable) {} }, 3_000L)
        com.velunara.browser.unit.VelunaraHighRefreshRateManager.applyHighRefreshRate(this)
        applyImmersiveFullscreen()
        com.velunara.browser.engine.gecko.VelunaraEngineStore.pendingTabSelectionOnResume?.let { pendingId ->
            com.velunara.browser.engine.gecko.VelunaraEngineStore.pendingTabSelectionOnResume = null
            viewModel.selectTab(pendingId)
        }
        try {
            window.decorView.isFocusableInTouchMode = true
            window.decorView.requestFocus()
        } catch (_: Throwable) { }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        com.velunara.browser.ui.components.VelunaraRuntimePermissionBridge.handlePermissionsResult(
            requestCode,
            permissions,
            grantResults
        )
        browserFeatures?.onPermissionsResult(requestCode, permissions, grantResults)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.handleActivityResult(requestCode, resultCode, data)) {
            return
        }
        if (browserFeatures?.onActivityResult(requestCode, resultCode, data) == true) {
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        browserFeatures?.onPictureInPictureModeChanged(isInPictureInPictureMode)
    }

    private var newIntentReceived = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        newIntentReceived = true
        setIntent(intent)
        handleIncomingIntent(intent)
    }


    // Subsystem Delegation & Navigation Methods


    fun getOrCreateTabViewController(): VelunaraTabViewController {
        if (singleTabViewController == null) {
            singleTabViewController = VelunaraTabViewController(this)
        }
        return singleTabViewController!!
    }


    fun getCurrentTabSurface(): VelunaraTabSurface {
        return getOrCreateTabViewController()
    }

    @JvmOverloads
    fun addAlbum(title: String?, url: String?, foreground: Boolean = true, incognito: Boolean = false) {
        val effectiveUrl = if (url.isNullOrBlank()) "about:home" else url
        viewModel.openNewTab(effectiveUrl, selectTab = foreground, private = incognito)
        if (incognito) com.velunara.browser.live.VelunaraLiveActionBus.postSimple(com.velunara.browser.live.LiveEventKind.INCOGNITO_STATE, "incognito", "Private tab", "History and cookies won't be saved")
    }

    @JvmOverloads
    fun addAlbumInGroup(
        title: String?,
        url: String?,
        foreground: Boolean,
        groupId: String?,
        groupTitle: String?,
        incognito: Boolean = false
    ) {
        val effectiveUrl = if (url.isNullOrBlank()) "about:home" else url
        viewModel.openNewTab(effectiveUrl, selectTab = foreground, private = incognito, groupId = groupId, groupTitle = groupTitle)
    }

    fun selectTab(controller: AlbumController?) {
        showAlbum(controller)
    }

    fun closeTab(controller: AlbumController?) {
        removeAlbum(controller)
    }

    fun switchAdjacentTab(direction: Int) {
        if (direction > 0) {
            viewModel.switchToNextTab()
        } else {
            viewModel.switchToPreviousTab()
        }
    }

    fun nextAlbumController(next: Boolean): AlbumController? {
        switchAdjacentTab(if (next) 1 else -1)
        return currentAlbumController
    }

    fun restoreTab(
        title: String?,
        url: String?,
        index: Int,
        isIncognito: Boolean,
        groupId: String?,
        groupTitle: String?,
        groupColorHex: String?,
        keepOverviewOpen: Boolean
    ): AlbumController? {
        val effectiveUrl = if (url.isNullOrBlank()) "about:home" else url
        viewModel.openNewTab(
            url = effectiveUrl,
            selectTab = false,
            private = isIncognito,
            groupId = groupId,
            groupTitle = groupTitle,
            keepSwitcherOpen = keepOverviewOpen
        )
        return null
    }

    fun saveOpenedTabs() {
        VelunaraSessionRestoreManager.saveSession(this, isStopping = false)
    }

    @JvmOverloads
    fun openSettingsScreen(category: SettingsCategory? = null) {
        viewModel.openSettings(category ?: SettingsCategory.OVERVIEW)
    }

    fun openApiIntegrationsHub() {
        viewModel.openSettings(SettingsCategory.API_INTEGRATIONS)
    }

    fun showDownloads() {
        viewModel.openDownloads()
    }

    fun showBookmarksPage() { viewModel.openBookmarks() }
    fun showBookmarks() { viewModel.openBookmarks() }
    fun showBookmarksSheet() { viewModel.openBookmarks() }
    fun showHistoryScreen() { viewModel.openHistory() }
    fun showOmniboxPage(initialQuery: String? = null) {
        viewModel.openOmnibox(initialQuery)
    }
    fun showExtensionsScreen() { viewModel.openExtensions() }
    fun showQuickTools() {
        com.velunara.browser.ui.components.VelunaraQuickToolsBridge.showQuickTools(this)
    }
    private var readerOverlayView: androidx.compose.ui.platform.ComposeView? = null
    var isReaderOverlayShowing by androidx.compose.runtime.mutableStateOf(false)
        private set

    private fun consumePendingOverlayBackAction() {
        val action = pendingOverlayBackAction
        pendingOverlayBackAction = null
        action?.let {
            try { it.run() } catch (_: Throwable) {}
        }
    }

    fun dismissReaderOverlay(): Boolean {
        val overlay = readerOverlayView ?: return false
        readerOverlayView = null
        isReaderOverlayShowing = false
        (overlay.parent as? android.view.ViewGroup)?.removeView(overlay)
        consumePendingOverlayBackAction()
        com.velunara.browser.live.VelunaraLiveActionBus.postSimple(
            com.velunara.browser.live.LiveEventKind.READER_MODE,
            "reader",
            "Reader mode off"
        )
        return true
    }

    fun showReaderMode() {
        if (dismissReaderOverlay()) return
        val tab = viewModel.activeTab.value
        if (tab != null) {
            val curUrl = tab.content.url
            if (!curUrl.startsWith("http://", ignoreCase = true) && !curUrl.startsWith("https://", ignoreCase = true)) {
                com.velunara.browser.view.VelunaraToast.show(this, "Reader mode is available on web articles")
                return
            }
            val gs = tab.engineState.engineSession?.let {
                com.velunara.browser.engine.gecko.VelunaraEngineBridge.extractGeckoSession(it)
            }
            com.velunara.browser.compose.reader.VelunaraReaderBridge.extractArticle(this, gs, curUrl, tab.content.title) { article ->
                if (isFinishing || isDestroyed) return@extractArticle
                if (article == null || article.contentText.isBlank()) {
                    com.velunara.browser.view.VelunaraToast.show(this, "Couldn't extract article text from this page")
                    return@extractArticle
                }
                dismissReaderOverlay()
                val host = findViewById<android.view.ViewGroup>(android.R.id.content) ?: return@extractArticle
                val view = com.velunara.browser.compose.reader.VelunaraReaderBridge.createReaderView(this, article) {
                    dismissReaderOverlay()
                }
                readerOverlayView = view
                isReaderOverlayShowing = true
                pendingOverlayBackAction = null
                host.addView(
                    view,
                    android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
                com.velunara.browser.live.VelunaraLiveActionBus.postSimple(
                    com.velunara.browser.live.LiveEventKind.READER_MODE,
                    "reader",
                    "Reader mode on"
                )
            }
            return
        }
        val controller = currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController
        if (controller != null) {
            val isReader = controller.url?.startsWith("about:reader?url=") == true
            controller.toggleReaderMode(!isReader)
            com.velunara.browser.live.VelunaraLiveActionBus.postSimple(com.velunara.browser.live.LiveEventKind.READER_MODE, "reader", if (isReader) "Reader mode off" else "Reader mode on")
        }
    }
    fun showDeleteScreen() {
        viewModel.openDelete()
    }
    fun showSafeLocker() {
        viewModel.openSafeLocker()
    }
    // Sends a link to another device that syncs to the same folder.
    fun showSendToDevice(title: String, url: String) {
        if (!com.velunara.browser.account.sync.VelunaraFolderSync.configured.value) {
            android.widget.Toast.makeText(this, "Set up sync in Account & Sync first", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        val devices = com.velunara.browser.account.sync.VelunaraFolderSync.devices.value
        if (devices.isEmpty()) {
            android.widget.Toast.makeText(this, "No other devices yet. Sync on your other device first.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Send to device")
            .setItems(devices.map { it.name }.toTypedArray()) { _, i ->
                com.velunara.browser.account.sync.VelunaraFolderSync.sendTab(this, devices[i].id, title, url)
                android.widget.Toast.makeText(this, "Sending to ${devices[i].name}…", android.widget.Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
    // Refreshes the thumbnail of the tab on screen so the tab manager never shows a stale frame.
    fun captureVisibleTabThumbnail() {
        try {
            val curTab = viewModel.activeTab.value
            if (curTab != null && com.velunara.browser.unit.VelunaraBrowserUtils.isHomePage(curTab.content.url)) {
                val root = findViewById<View>(android.R.id.content) ?: window.decorView
                com.velunara.browser.unit.TabThumbnailCapture.capture(
                    rootView = root,
                    tabId = curTab.id,
                    isPrivate = curTab.content.private,
                    isHome = true
                )
            } else {
                (currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController)?.updatePreviewCache(true)
                com.velunara.browser.compose.engine.VelunaraViewportThumbnailer.capture?.invoke()
            }
        } catch (_: Throwable) {}
    }
    fun captureBrowserMainPreview() {
        val root = findViewById<View>(android.R.id.content) ?: window.decorView
        com.velunara.browser.predictive.VelunaraContentSnapshot.capture(root)
    }
    fun searchOnSite() {
        viewModel.openFindInPage()
    }
    fun setSelectedTab() {
        when (overViewTab) {
            getString(R.string.album_title_bookmarks) -> viewModel.openBookmarks()
            getString(R.string.album_title_history) -> viewModel.openHistory()
            else -> viewModel.setTabSwitcherOpen(true)
        }
    }
    fun showDialogFilter() {
        com.velunara.browser.ui.components.BrowserDialogManager.showDialogFilter(this)
    }
    fun showDialogCustomSearches(url: String) {
        com.velunara.browser.ui.components.BrowserDialogManager.showDialogCustomSearches(this, url)
    }
    fun doubleTapsQuit() { finish() }
    fun maybePromptDefaultBrowser() {
        com.velunara.browser.ui.components.VelunaraBrowserPermissionDialog.maybePromptDefaultBrowser(this, false)
    }
    private fun resolveActiveGeckoSessionForPrint(): Pair<org.mozilla.geckoview.GeckoSession?, Pair<String, String>> {
        val tab = viewModel.activeTab.value
        val gsFromStore = tab?.engineState?.engineSession?.let {
            com.velunara.browser.engine.gecko.VelunaraEngineBridge.extractGeckoSession(it)
        }
        if (gsFromStore != null) {
            return gsFromStore to (tab.content.url to tab.content.title)
        }
        val controller = currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController
        return controller?.getGeckoSession() to ((controller?.url ?: "") to (controller?.title ?: ""))
    }

    private fun saveGeckoSessionAsPdf(
        gs: org.mozilla.geckoview.GeckoSession,
        outputStream: java.io.OutputStream,
        callback: (Boolean) -> Unit
    ) {
        try {
            val result = gs.saveAsPdf()
            if (result == null) {
                try { outputStream.close() } catch (_: Throwable) {}
                callback(false)
                return
            }
            result.accept(
                { pdfStream ->
                    val ok = try {
                        if (pdfStream == null) {
                            try { outputStream.close() } catch (_: Throwable) {}
                            false
                        } else {
                            pdfStream.use { input -> outputStream.use { out -> input.copyTo(out) } }
                            true
                        }
                    } catch (_: Throwable) {
                        false
                    }
                    callback(ok)
                },
                { _ ->
                    try { outputStream.close() } catch (_: Throwable) {}
                    callback(false)
                }
            )
        } catch (_: Throwable) {
            try { outputStream.close() } catch (_: Throwable) {}
            callback(false)
        }
    }

    fun savePageOffline() {
        val (gs, meta) = resolveActiveGeckoSessionForPrint()
        val (curUrl, curTitle) = meta
        if (gs != null && curUrl.isNotBlank() && !curUrl.startsWith("about:")) {
            try {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val titleSafe = (curTitle.ifBlank { "Page" }).replace(Regex("[^a-zA-Z0-9.-]"), "_")
                val targetPdf = java.io.File(downloadsDir, "$titleSafe.pdf")
                val fos = java.io.FileOutputStream(targetPdf)
                saveGeckoSessionAsPdf(gs, fos) { success ->
                    runOnUiThread {
                        if (success) {
                            com.velunara.browser.view.VelunaraToast.show(this, "Saved to Downloads: ${targetPdf.name}")
                        } else {
                            try { targetPdf.delete() } catch (_: Throwable) {}
                            com.velunara.browser.view.VelunaraToast.show(this, "Failed to save offline page")
                        }
                    }
                }
            } catch (_: Throwable) {
                com.velunara.browser.view.VelunaraToast.show(this, "Failed to save offline page")
            }
        }
    }

    fun createWebPrintJob(webView: Any?) {
        val (gs, meta) = resolveActiveGeckoSessionForPrint()
        val (_, curTitle) = meta
        val printManager = getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager == null || gs == null) {
            savePageOffline()
            return
        }
        val jobName = "${curTitle.ifBlank { "Velunara Web Document" }} Document"
        val adapter = object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: android.print.PrintAttributes?,
                newAttributes: android.print.PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = android.print.PrintDocumentInfo.Builder(jobName)
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("No output destination")
                    return
                }
                val fos = java.io.FileOutputStream(destination.fileDescriptor)
                saveGeckoSessionAsPdf(gs, fos) { success ->
                    if (success) {
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } else {
                        callback?.onWriteFailed("Print to PDF failed")
                    }
                }
            }
        }
        printManager.print(jobName, adapter, android.print.PrintAttributes.Builder().build())
    }
    fun updateBackCallbackState() { }
    fun updateOmniBox() { }
    fun settlePillFraction(target: Float) {
        val current = com.velunara.browser.ui.components.BarCollapseState.collapsedFraction
        pillMorphAnimator?.cancel()
        if (kotlin.math.abs(current - target) < 0.001f || com.velunara.browser.motion.MotionGate.isReduceMotion(this)) {
            com.velunara.browser.ui.components.BarCollapseState.setFraction(target)
            return
        }
        // Gecko uses dynamic toolbar + clipping + translation (no viewport resize on flip),
        // so bars animate immediately with zero startDelay.
        pillMorphAnimator = android.animation.ValueAnimator.ofFloat(current, target).apply {
            // Emphasized-decelerate (0.2,0,0,1) reached the PILL page hand-off (42%) in ~2 frames,
            // so the page jumped by the whole bar height almost instantly (the scroll "shutter").
            // Standard easing spreads the page shift over ~110ms of the 280ms morph.
            duration = 280L
            interpolator = android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f)
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                com.velunara.browser.ui.components.BarCollapseState.setFraction(f)
            }
            start()
        }
    }

    fun animateAddressBarCollapse(collapse: Boolean) {
        if (!sp.getBoolean("sp_hide_bars_on_scroll", true)) {
            if (com.velunara.browser.ui.components.BarCollapseState.collapsedFraction > 0f ||
                com.velunara.browser.ui.components.BarCollapseState.isCollapsed
            ) {
                settlePillFraction(0f)
            }
            return
        }
        val target = if (collapse) 1f else 0f
        if (com.velunara.browser.ui.components.BarCollapseState.isCollapsed == collapse &&
            kotlin.math.abs(com.velunara.browser.ui.components.BarCollapseState.collapsedFraction - target) < 0.001f
        ) {
            return
        }
        settlePillFraction(target)
    }

    fun updateVideoDimensions(width: Int, height: Int) {
        currentVideoWidth = width
        currentVideoHeight = height
    }

    fun setCustomFullscreen(fullscreen: Boolean) {
        isCustomFullscreenState = fullscreen
        runOnUiThread { applyImmersiveFullscreen() }
    }

    fun resolveCurrentTabUrl(): String = viewModel.activeUrl.value

    fun copyLink(url: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("URL", url)
        clipboard?.setPrimaryClip(clip)
    }

    fun shareLink(title: String, url: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_TITLE, title)
            type = "text/plain"
        }
        startActivity(Intent.createChooser(sendIntent, null))
    }

    fun saveBookmark(title: String, url: String) {
        if (url.isNotBlank() && !url.startsWith("about:")) {
            viewModel.saveBookmark(title, url)
        }
    }
    fun toggleBookmark(title: String, url: String): Boolean {
        if (url.isBlank() || url.startsWith("about:")) return false
        val repo = com.velunara.browser.database.HistoryBookmarkRepository(this)
        val exists = try { repo.checkBookmark(url) } catch (_: Throwable) { false }
        viewModel.toggleBookmark(title, url)
        return !exists
    }

    fun evaluateJavascriptInActiveTab(script: String, callback: ValueCallback<String>?) {
        val tab = viewModel.activeTab.value
        val gs = tab?.engineState?.engineSession?.let { com.velunara.browser.engine.gecko.VelunaraEngineBridge.extractGeckoSession(it) }
            ?: (currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController)?.getGeckoSession()
        if (gs != null) {
            com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.evaluateJavascript(gs, script) { result ->
                callback?.onReceiveValue(result)
            }
        } else {
            val ctrl = currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController
            ctrl?.evaluateJavascript(script) { result ->
                callback?.onReceiveValue(result)
            }
        }
    }

    fun evaluateJavascriptInActiveTab(script: String, callback: ((String?) -> Unit)? = null) {
        val tab = viewModel.activeTab.value
        val gs = tab?.engineState?.engineSession?.let { com.velunara.browser.engine.gecko.VelunaraEngineBridge.extractGeckoSession(it) }
            ?: (currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController)?.getGeckoSession()
        if (gs != null) {
            com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.evaluateJavascript(gs, script, callback)
        } else {
            val ctrl = currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController
            ctrl?.evaluateJavascript(script, callback)
        }
    }

    // Captures the visible GeckoView pixels of the active web page on the UI thread.
    fun captureActivePagePixels(callback: (android.graphics.Bitmap?) -> Unit) {
        runOnUiThread {
            val viewportCapture = com.velunara.browser.compose.engine.VelunaraViewportThumbnailer.capturePagePixels
            if (viewportCapture != null) {
                viewportCapture(callback)
                return@runOnUiThread
            }
            val controller = currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController
            if (controller != null) {
                controller.captureFullPageBitmap(callback)
                return@runOnUiThread
            }
            callback(null)
        }
    }

    val presentedScreens = java.util.Stack<View>()
    val hasPresentedScreens: Boolean get() = presentedScreens.isNotEmpty()

    // Observable by Compose (the Stack is not): lets the root decide when the system may handle Back.
    var presentedScreenCount by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    private fun syncPresentedCount() { presentedScreenCount = presentedScreens.size }

    @JvmOverloads
    fun dismissTopPresentedScreen(animate: Boolean = true): Boolean {
        if (presentedScreens.isNotEmpty()) {
            val screen = presentedScreens.pop()
            syncPresentedCount()
            val content = findViewById<android.view.ViewGroup>(android.R.id.content)
            if (animate) {
                screen.animate()
                    .alpha(0f)
                    .translationY(80f)
                    .setDuration(180L)
                    .withEndAction {
                        content?.removeView(screen)
                        consumePendingOverlayBackAction()
                    }
                    .start()
            } else {
                screen.animate().cancel()
                content?.removeView(screen)
                consumePendingOverlayBackAction()
            }
            return true
        }
        return false
    }

    fun performBackNavigation() {
        if (dismissReaderOverlay()) {
            return
        }
        if (dismissTopPresentedScreen()) {
            return
        }
        if (canBrowserGoBack()) {
            if (!viewModel.goBack()) {
                (currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController)?.goBack()
            }
        } else {
            onBackPressedDispatcher.onBackPressed()
        }
    }
    fun resetRefreshState() { }
    fun hideRefreshAndProgressOverlays() { }
    fun onActivePageLoadFinished() { }
    fun reloadCurrentBrowserTab() {
        viewModel.reload()
    }
    fun canBrowserGoBack(): Boolean =
        viewModel.canGoBack.value || ((currentAlbumController as? com.velunara.browser.browser.VelunaraTabViewController)?.canGoBack() == true)
    fun restoreBrowserInputFocus() { }

    fun triggerRebirth(ctx: Context) {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        ctx.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }

    fun updatePipParams(enableAutoEnter: Boolean) {
        BrowserMediaDelegate.updatePipParams(this, enableAutoEnter)
    }
    fun triggerSystemPipMode() {
        BrowserMediaDelegate.triggerSystemPipMode(this)
    }

    fun installPwaShortcut() {
        com.velunara.browser.pwa.VelunaraPwaManager(this, currentAlbumController, null).installCurrentPwa(this)
    }
    val isCurrentTabHomeOrBlank: Boolean
        get() = viewModel.activeUrl.value.isBlank() || viewModel.activeUrl.value == "about:home" 
    fun isActualWebPage(url: String): Boolean =
        url.isNotBlank() && !url.startsWith("about:")

    fun adoptPreparedWindow(source: VelunaraTabViewController?, request: mozilla.components.concept.engine.window.WindowRequest?) {
        if (request == null) return
        val tabId = java.util.UUID.randomUUID().toString()
        val isIncognito = source?.isIncognito ?: false
        com.velunara.browser.engine.gecko.VelunaraEngineStore.createTabSession(
            context = this,
            tabId = tabId,
            url = request.url ?: "about:blank",
            isIncognito = isIncognito,
            select = true
        )
        viewModel.selectTab(tabId)
    }
    fun closeContentWindow(source: VelunaraTabViewController?) {
        source?.let { removeAlbum(it) }
    }
    fun adoptPopupGeckoSession(popupSession: org.mozilla.geckoview.GeckoSession?, targetUrl: String?, isIncognito: Boolean) {
        adoptPopupGeckoSession(popupSession, targetUrl, isIncognito, true)
    }
    fun adoptPopupGeckoSession(popupSession: org.mozilla.geckoview.GeckoSession?, targetUrl: String?, isIncognito: Boolean, activate: Boolean) {
        val tabId = java.util.UUID.randomUUID().toString()
        val url = targetUrl?.takeIf { it.isNotBlank() } ?: "about:blank"
        val pair = com.velunara.browser.engine.gecko.VelunaraEngineStore.createTabSession(
            context = this,
            tabId = tabId,
            url = url,
            isIncognito = isIncognito,
            select = activate
        )
        if (popupSession != null) {
            com.velunara.browser.engine.gecko.VelunaraEngineBridge.attachGeckoSessionToEngineSession(pair.second, popupSession)
        }
        if (activate) {
            viewModel.selectTab(tabId)
        }
    }

    fun isActionDispatchable(intent: Intent): Boolean = true
    fun dispatchIntent(intent: Intent) { handleIncomingIntent(intent) }

    fun presentComposeScreen(screen: View?) {
        presentComposeScreen(screen, true)
    }

    fun presentComposeScreen(screen: View?, animate: Boolean) {
        if (screen == null) return
        val content = findViewById<android.view.ViewGroup>(android.R.id.content) ?: return
        if (screen.parent != null) {
            (screen.parent as? android.view.ViewGroup)?.removeView(screen)
        }
        screen.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        if (animate) {
            screen.alpha = 0f
            screen.translationY = 80f
            content.addView(screen)
            screen.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(240L)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        } else {
            content.addView(screen)
        }
        presentedScreens.push(screen)
        syncPresentedCount()
    }

    fun clearContentFrameKeepingTabs() {
        val content = findViewById<android.view.ViewGroup>(android.R.id.content)
        while (presentedScreens.isNotEmpty()) {
            val screen = presentedScreens.pop()
            content?.removeView(screen)
        }
        syncPresentedCount()
    }

    fun onTabUrlStarted(webView: AlbumController?, url: String?) { }


    // BrowserController Implementation


    override fun updateProgress(progress: Int) { }

    override fun showAlbum(albumController: AlbumController?) {
        showAlbum(albumController, null)
    }

    fun showAlbum(albumController: AlbumController?, targetUrl: String?) {
        captureVisibleTabThumbnail()
        currentAlbumController = albumController
        val id = albumController?.tabId?.takeIf { it.isNotBlank() }
        if (id != null) {
            viewModel.selectTab(id)
        }
        if (!targetUrl.isNullOrBlank()) {
            viewModel.loadUrl(targetUrl)
        }
    }

    override fun removeAlbum(albumController: AlbumController?) {
        val id = albumController?.tabId?.takeIf { it.isNotBlank() }
            ?: viewModel.browserState.value.selectedTabId
        id?.let { viewModel.closeTab(it) }
    }

    override fun showFileChooser(filePathCallback: ValueCallback<Array<Uri>>?, fileChooserParams: WebChromeClient.FileChooserParams?) {
        this.filePathCallback = filePathCallback
        this.mFilePathCallback = filePathCallback
        // Always Velunara's own picker, never the Android system chooser.
        com.velunara.browser.compose.file.VelunaraUploadChooser.show(this, filePathCallback, fileChooserParams) {
            filePathCallback?.onReceiveValue(null)
        }
    }

    override fun onShowCustomView(view: View?, callback: WebChromeClient.CustomViewCallback?) { }

    override fun onHideCustomView() { }

    override fun showOverview() {
        viewModel.setTabSwitcherOpen(true)
    }

    override fun hideOverview() {
        viewModel.setTabSwitcherOpen(false)
    }

    override fun hideOverflow() {
        viewModel.setMenuOpen(false)
    }

    override fun hideSearch() {
        viewModel.setOmniboxOpen(false)
    }

    override fun showDialogFastToggle(title: String?, url: String?, floatingActionButton: FloatingActionButton?) {
        com.velunara.browser.ui.components.BrowserDialogManager.showDialogFilter(this)
    }

    override fun setProfileIcon(floatingActionButton: FloatingActionButton?, url: String?) { }

    override fun showOverflow(
        dialog: Dialog?,
        view: View?,
        hideMenu: Int,
        title: String?,
        url: String?,
        adapterRecord: RecordListAdapter?,
        recordList: List<Record>?,
        location: Int
    ) {
        viewModel.setMenuOpen(true)
    }


    // Intent Handling


    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        if (intent.hasExtra(com.velunara.browser.engine.gecko.VelunaraWebNotificationDelegate.EXTRA_WEB_NOTIFICATION_CLICK_ID)) {
            val notificationId = intent.getIntExtra(com.velunara.browser.engine.gecko.VelunaraWebNotificationDelegate.EXTRA_WEB_NOTIFICATION_CLICK_ID, 0)
            intent.removeExtra(com.velunara.browser.engine.gecko.VelunaraWebNotificationDelegate.EXTRA_WEB_NOTIFICATION_CLICK_ID)
            com.velunara.browser.engine.gecko.VelunaraWebNotificationDelegate.handleClick(notificationId)
            return
        }

        // Update notifications reopen the same GitHub release checker so the sheet uses
        // the current release metadata and ABI-specific APK URL. Consume the action so a
        // rotation does not trigger a second request.
        if (intent.action == "com.velunara.browser.action.SHOW_UPDATE") {
            intent.action = Intent.ACTION_MAIN
            intent.removeExtra("update_version")
            intent.removeExtra("update_url")
            com.velunara.browser.unit.VelunaraUpdateUtils.checkForUpdates(this, isLaunchCheck = false)
            return
        }

        // Download notifications (live progress, completion, failure) and the island open the
        // Downloads screen with this extra. Consume it so a rotation/recreate does not reopen it.
        if (intent.getBooleanExtra("open_downloads", false)) {
            intent.removeExtra("open_downloads")
            viewModel.openDownloads()
            return
        }

        val action = intent.action
        val shouldDeferForSplash = com.velunara.browser.compose.splash.VelunaraSplashState.splashActive.value
        val shouldDeferForAppLock = !isSessionUnlockedForAppLock && isAppLockConfiguredAndEnabled()
        val isDeferrableAction = action != null && (
            action.startsWith("com.velunara.browser.action.OPEN_") ||
                action == Intent.ACTION_PROCESS_TEXT ||
                action == Intent.ACTION_VIEW
            )
        if ((shouldDeferForSplash || shouldDeferForAppLock) && isDeferrableAction) {
            pendingIncomingIntent = Intent(intent)
            if (intent === this.intent && action.startsWith("com.velunara.browser.action.OPEN_")) {
                intent.action = Intent.ACTION_MAIN
            }
            if (shouldDeferForAppLock && !shouldDeferForSplash) {
                maybeShowAppLockOnForeground()
            }
            return
        }

        // A widget button's action is one-shot: clear it so a rotation or recreate doesn't run it again.
        if (action != null && action.startsWith("com.velunara.browser.action.OPEN_")) {
            intent.action = Intent.ACTION_MAIN
        }
        val data = intent.dataString
        val dataUri = intent.data

        // Handle WebExtension .xpi installation
        if (dataUri != null && (intent.type == "application/x-xpinstall" || dataUri.path?.endsWith(".xpi") == true)) {
            VelunaraExtensionManager.installFromContentUri(this, dataUri) { success, _ ->
                if (success) {
                    viewModel.openExtensions()
                }
            }
            return
        }

        // Handle Velunara sync files (.psync): decrypt with the passphrase and add their contents here
        if (dataUri != null && com.velunara.browser.account.sync.VelunaraSyncImport.isSyncFile(this, dataUri, intent.type)) {
            // One-shot: clear it so a rotation or recreate doesn't open the dialog again.
            intent.data = null
            intent.action = Intent.ACTION_MAIN
            com.velunara.browser.account.sync.VelunaraSyncImport.handle(this, dataUri)
            return
        }

        if (Intent.ACTION_PROCESS_TEXT == action) {
            val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            if (!text.isNullOrBlank()) {
                viewModel.openAiSheet(query = "", selectedQuote = text)
            }
            return
        }

        when (action) {
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_NEW_TAB -> {
                viewModel.openNewTab("about:home", selectTab = true, private = false)
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO -> {
                viewModel.openNewTab("about:home", selectTab = true, private = true)
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_BOOKMARKS -> {
                viewModel.openBookmarks()
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_DOWNLOADS -> {
                viewModel.openDownloads()
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_AI_SEARCH -> {
                val query = intent.getStringExtra("query")
                    ?: intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: ""
                viewModel.openAiSheet(query)
            }
            // The search bar opens the search page on the current tab (it used to just open a blank new tab).
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_SEARCH -> {
                viewModel.openOmnibox()
            }
            // These two widget buttons had no handler at all, so tapping them only brought the app forward.
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE -> {
                com.velunara.browser.ui.components.VelunaraVoiceSearchBridge.showVoiceSearchSheet(this) { result ->
                    if (result.isNotBlank()) viewModel.loadUrl(result.trim())
                }
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_LENS,
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_SNAP_CAMERA -> {
                val scannerIntent = Intent(this, com.velunara.browser.lens.VelunaraScannerActivity::class.java)
                startActivity(scannerIntent)
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_MENU -> {
                viewModel.setMenuOpen(true)
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_TABS -> {
                viewModel.dismissAllOverlays()
                viewModel.setTabSwitcherOpen(true)
            }
            com.velunara.browser.widget.VelunaraSearchWidgetProvider.ACTION_OPEN_HISTORY -> {
                viewModel.openHistory()
            }
            com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.ACTION_CLOSE_INCOGNITO -> {
                viewModel.closeAllTabs(isIncognitoOnly = true)
            }
            Intent.ACTION_VIEW -> {
                if (!data.isNullOrBlank()) {
                    val customTabUrl = com.velunara.browser.customtabs.VelunaraCustomTabActivity.webUrl(data)
                    if (customTabUrl != null &&
                        intent.hasExtra(androidx.browser.customtabs.CustomTabsIntent.EXTRA_SESSION) &&
                        !intent.getBooleanExtra("velunara_force_full_browser", false) &&
                        sp.getBoolean("sp_custom_tabs_enabled", true)
                    ) {
                        val customTabIntent = Intent(intent).apply {
                            setClass(this@MainActivity, com.velunara.browser.customtabs.VelunaraCustomTabActivity::class.java)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        // A recreated MainActivity must not dispatch the already opened Custom Tab.
                        intent.removeExtra(androidx.browser.customtabs.CustomTabsIntent.EXTRA_SESSION)
                        intent.action = Intent.ACTION_MAIN
                        startActivity(customTabIntent)
                        if (!com.velunara.browser.unit.VelunaraBrowserUtils.isLiveSessionActive()) {
                            finish()
                        } else {
                            moveTaskToBack(true)
                        }
                        return
                    }
                    viewModel.dismissAllOverlays()
                    val openPrivate = intent.getBooleanExtra("com.velunara.browser.extra.OPEN_PRIVATE_TAB", false)
                    val openInNewTab = intent.getBooleanExtra(VelunaraQuickSearchActivity.EXTRA_OPEN_IN_NEW_TAB, false)
                    intent.removeExtra("com.velunara.browser.extra.OPEN_PRIVATE_TAB")
                    intent.removeExtra(VelunaraQuickSearchActivity.EXTRA_OPEN_IN_NEW_TAB)
                    val currentTabs = com.velunara.browser.engine.gecko.VelunaraEngineStore.getStore(this).state.tabs
                    val onlyBlankHome = !openPrivate &&
                        currentTabs.size == 1 &&
                        com.velunara.browser.unit.VelunaraBrowserUtils.isHomePage(currentTabs[0].content.url)
                    if (openPrivate || (openInNewTab && !onlyBlankHome)) {
                        viewModel.openNewTab(url = data, selectTab = true, private = openPrivate)
                    } else {
                        viewModel.loadUrl(data)
                    }
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) {
                        viewModel.dismissAllOverlays()
                        com.velunara.browser.live.VelunaraLiveActionBus.postSimple(com.velunara.browser.live.LiveEventKind.SHARED_TO_VELUNARA, "shared", "Shared to Velunara", text.take(60))
                        viewModel.loadUrl(text)
                    }
                }
            }
        }
    }
}
