package com.velunara.browser

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Bundle
import android.os.Process
import android.util.Log
import androidx.preference.PreferenceManager
import com.velunara.browser.predictive.VelunaraPredictiveJunction
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.unit.TabThumbnailCache
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// Custom Application class for Velunara Browser written in Kotlin. Initializes predictive junctions and Gecko runtime during early app process launch.
@HiltAndroidApp
class VelunaraApplication : Application(), androidx.work.Configuration.Provider {

    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .build()

    private var lastNightModeBits: Int = 0
    private var startedActivityCount: Int = 0
    private var liveMainActivityCount: Int = 0
    private var lastActivityRef: java.lang.ref.WeakReference<Activity>? = null

    private val wallpaperChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_WALLPAPER_CHANGED) return
            // Invalidate old clean captures before rebaking so stale launcher crops don't shadow the new wallpaper.
            try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.invalidateCaptures(this@VelunaraApplication) } catch (_: Throwable) {}
            try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(this@VelunaraApplication) } catch (_: Throwable) {}
        }
    }

    // Sliders fire many changes a second; coalesce them into one widget redraw.
    private val glassWidgetHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val glassWidgetRefresh = Runnable { VelunaraSearchWidgetProvider.updateAllWidgets(this@VelunaraApplication) }

    private val widgetThemePrefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "sp_theme_config" || key == "sp_force_dark_mode") {
            val sp = PreferenceManager.getDefaultSharedPreferences(this@VelunaraApplication)
            com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncTheme(sp)
        }
        if (key != null && key.startsWith("sp_liquid_glass_")) {
            // Master switch, widget switch, sheen, refraction, refraction width, alpha...: the widgets draw from these.
            glassWidgetHandler.removeCallbacks(glassWidgetRefresh)
            glassWidgetHandler.postDelayed(glassWidgetRefresh, 250L)
            return@OnSharedPreferenceChangeListener
        }
        if (key == null || com.velunara.browser.ui.theme.VelunaraFontPrefs.isFontKey(key)) {
            com.velunara.browser.widget.glance.VelunaraWidgetShapes.clear()
            VelunaraSearchWidgetProvider.updateAllWidgets(this@VelunaraApplication)
            return@OnSharedPreferenceChangeListener
        }
        when (key) {
            "sp_theme_config",
            "sp_palette_id",
            "useDynamicColor",
            "sp_amoled",
            "sp_color_style",
            "sp_expressive_colors",
            "sp_search_engine" -> {
                VelunaraSearchWidgetProvider.updateAllWidgets(this@VelunaraApplication)
            }
        }
    }

    override fun attachBaseContext(base: Context) {
        try {
            if (isMainProcess(base)) {
                com.velunara.browser.logger.VelunaraAppLogger.init(base)
            }
        } catch (_: Throwable) {}
        super.attachBaseContext(VelunaraAndroidUtils.applyLanguage(base))
    }

    override fun onCreate() {
        super.onCreate()
        // GeckoView starts helper processes for GPU, content tabs and crash
        // handling. Android creates our Application in each of them too. Only the
        // main browser process should run app/logger/pref/GeckoRuntime initialization.
        if (!isMainProcess()) {
            Log.i(TAG, "Skipping browser initialization in helper process")
            return
        }
        com.velunara.browser.download.VelunaraDownloadResumer.install(this)
        instance = this
        com.velunara.browser.ui.glass.GlassPrefs.init(this)
        // Initializes default user preferences and settings.
        com.velunara.browser.account.progress.VelunaraProgressStore.init(this)

        // One-time migration: purge stale Google Lens / snap photo provider preference
        try {
            val velunaraPrefs = getSharedPreferences("velunara_settings", Context.MODE_PRIVATE)
            if (velunaraPrefs.contains("sp_snap_photo_provider")) {
                velunaraPrefs.edit().remove("sp_snap_photo_provider").apply()
            }
            val defaultSp = PreferenceManager.getDefaultSharedPreferences(this)
            if (defaultSp.contains("sp_snap_photo_provider")) {
                defaultSp.edit().remove("sp_snap_photo_provider").apply()
            }
        } catch (_: Throwable) {}

        try {
            com.velunara.browser.logger.VelunaraAppLogger.init(this)
            com.velunara.browser.logger.VelunaraLiveLogEngine.init(this)
            if (com.velunara.browser.logger.VelunaraLiveLogEngine.isEnabled) {
                com.velunara.browser.logger.VelunaraMainThreadWatchdog.start()
            }
            com.velunara.browser.download.VelunaraNotificationChannelOptimizer.install()

            // Stage 4: Startup reflection self-check for GeckoSession extraction
            com.velunara.browser.engine.gecko.VelunaraEngineBridge.selfCheckReflection(this)

            val runtime = com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.getOrCreate(this)
            // Stage 2: Call GeckoRuntime.warmUp() once on the main process after runtime creation
            runtime.warmUp()

            // GeckoView engine and SessionStorage construction require the UI thread. Defer
            // this until Application.onCreate returns so it does not delay activity startup.
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    com.velunara.browser.engine.gecko.VelunaraEngineStore.getEngine(this@VelunaraApplication)
                    Log.i(TAG, "Initialized GeckoEngine at application start for WebCompat")
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed to initialize GeckoEngine at application start: ${t.message}")
                }
                // Initialize Android Components session persistence alongside the
                // shared Gecko runtime. VelunaraEngineStore owns the BrowserStore and
                // AutoSave lifecycle; touching it here makes state persistence
                // available before the first tab is materialized, while retaining
                // the existing Velunara tab/session UI as the source of truth.
                try {
                    com.velunara.browser.engine.gecko.VelunaraEngineStore.getSessionStorage(this@VelunaraApplication)
                    // Fenix's three triggers (30 s foreground timer, background, tab/load changes).
                    // Writes stay blocked until the saved session has been restored into the store.
                    com.velunara.browser.engine.gecko.VelunaraEngineStore.startAutoSave(this@VelunaraApplication)
                } catch (t: Throwable) {
                    Log.w(TAG, "BrowserStore session persistence unavailable", t)
                }
            }
            com.velunara.browser.media.sniffer.VelunaraMediaGrabberInstaller.install(this)
            com.velunara.browser.browser.VelunaraAdBlockEngine.ensureInitialized(this)
            VelunaraPredictiveJunction.init(
                PreferenceManager.getDefaultSharedPreferences(this)
            )
            TabThumbnailCache.initDiskCache(this)
            com.velunara.browser.appleduo.AppleDuoManager.init(this)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    com.velunara.browser.compose.tabs.VelunaraWorkspaceManager.migrateWorkspaceChipsVisibility(this@VelunaraApplication)
                } catch (t: Throwable) {
                    Log.w(TAG, "Workspace chips migration failed", t)
                }
            }
            try {
                com.velunara.browser.profile.VelunaraProfileManager.init(this)
                com.velunara.browser.wallpaper.VelunaraWallpaperManager.init(this)
                com.velunara.browser.collections.VelunaraCollectionManager.init(this)
                com.velunara.browser.compose.downloads.VelunaraFetchDownloadBridge.ensureInitialized(this)
                com.velunara.browser.download.queue.DownloadQueueManager.start(this)
                // Storage maintenance runs after the last visible activity stops, away from startup.
            } catch (t: Throwable) {
                Log.w(TAG, "Early profile/wallpaper/download init failed", t)
            }
            Log.i(TAG, "Early engine initialization complete")
        } catch (e: Exception) {
            Log.e(TAG, "Failed early engine init", e)
        }

        // If Liquid Glass widgets are enabled but the wallpaper copy is missing (fresh install, or the
        // file was cleared), extract the current system wallpaper now so placed widgets can render
        // their glass on first compose, without requiring the user to open the aligner first.
        CoroutineScope(Dispatchers.IO).launch {
            try {
                com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(this@VelunaraApplication)
            } catch (t: Throwable) {
                Log.w(TAG, "Liquid glass cold-start rebake skipped", t)
            }
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                if (activity is com.velunara.browser.activity.MainActivity) {
                    liveMainActivityCount++
                }
            }
            override fun onActivityStarted(activity: Activity) {
                if (startedActivityCount == 0) {
                    VelunaraBrowserUtils.resetClearOnExitState()
                }
                startedActivityCount++
                lastActivityRef = java.lang.ref.WeakReference(activity)
            }
            override fun onActivityResumed(activity: Activity) {
                com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.setForegroundActivity(activity)
            }
            override fun onActivityPaused(activity: Activity) {
                if (com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.getForegroundActivity() === activity) {
                    com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.setForegroundActivity(null)
                }
            }
            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = maxOf(0, startedActivityCount - 1)
                if (startedActivityCount == 0) {
                    com.velunara.browser.engine.gecko.VelunaraStorageManager.cleanEphemeralStorage(this@VelunaraApplication)
                    com.velunara.browser.engine.gecko.VelunaraStorageManager.optimizeDatabases(this@VelunaraApplication)
                }
                if (startedActivityCount == 0 && activity.isFinishing && liveMainActivityCount <= 1 &&
                    (activity is com.velunara.browser.activity.MainActivity || liveMainActivityCount == 0)
                ) {
                    com.velunara.browser.logger.VelunaraAppLogger.markCleanExit(this@VelunaraApplication)
                    val sp = PreferenceManager.getDefaultSharedPreferences(this@VelunaraApplication)
                    if (sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)) {
                        VelunaraBrowserUtils.clearOnExit(this@VelunaraApplication)
                    }
                }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {
                if (activity is com.velunara.browser.activity.MainActivity) {
                    liveMainActivityCount = maxOf(0, liveMainActivityCount - 1)
                }
                if (startedActivityCount == 0 && activity.isFinishing && liveMainActivityCount == 0) {
                    com.velunara.browser.logger.VelunaraAppLogger.markCleanExit(this@VelunaraApplication)
                    val sp = PreferenceManager.getDefaultSharedPreferences(this@VelunaraApplication)
                    if (sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)) {
                        VelunaraBrowserUtils.clearOnExit(this@VelunaraApplication)
                    }
                }
            }
        })

        // One-time migration from sp_app_launch_animation -> sp_launch_style ("quantum" / "intro").
        try {
            com.velunara.browser.compose.splash.VelunaraSplashState.migrateLaunchStyleIfNeeded(
                PreferenceManager.getDefaultSharedPreferences(this)
            )
        } catch (_: Throwable) {}

        // One-time reset of the persisted launcher alias when the default artwork changed, so
        // legacy installs stop showing the old logo on the home screen after updating.
        try {
            com.velunara.browser.appicon.VelunaraAppIcons.ensureDefaultIconIfStale(this)
        } catch (_: Throwable) {}

        // Apply any queued app icon alias switch cleanly once the whole app moves to background.
        try {
            androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.addObserver(
                object : androidx.lifecycle.DefaultLifecycleObserver {
                    override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
                        com.velunara.browser.appicon.VelunaraAppIcons.applyPendingIfNeeded(
                            context = this@VelunaraApplication,
                            activity = lastActivityRef?.get()
                        )
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to register ProcessLifecycleOwner pending icon observer", t)
        }

        lastNightModeBits = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK

        // Live theme updates + custom (seed-based) palette cache + palette mixing.
        try {
            com.velunara.browser.ui.theme.VelunaraThemePrefs.install(this)
            com.velunara.browser.ui.theme.VelunaraCustomPalette.install(this)
            com.velunara.browser.ui.theme.VelunaraPaletteMix.install(this)
        } catch (t: Throwable) {
            Log.w(TAG, "Theme prefs init failed", t)
        }

        try {
            PreferenceManager.getDefaultSharedPreferences(this)
                .registerOnSharedPreferenceChangeListener(widgetThemePrefListener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register widget theme pref listener", e)
        }

        try {
            androidx.core.content.ContextCompat.registerReceiver(
                this,
                wallpaperChangeReceiver,
                IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register wallpaper change receiver", e)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!isMainProcess()) return
        try {
            com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.onTrimMemory(this, level)
            com.velunara.browser.engine.gecko.VelunaraEngineStore.onLowMemory(this, level)
        } catch (_: Throwable) {}
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (!isMainProcess()) return
        try {
            com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.onLowMemory(this)
            com.velunara.browser.engine.gecko.VelunaraEngineStore.onLowMemory(this, android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
            com.velunara.browser.unit.TabThumbnailCache.clearMemory()
        } catch (_: Throwable) {}
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val nightModeBits = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (nightModeBits != lastNightModeBits) {
            lastNightModeBits = nightModeBits
            try {
                VelunaraSearchWidgetProvider.updateAllWidgets(this)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to refresh widgets after night mode change", e)
            }
        }
    }

    private fun isMainProcess(context: Context = this): Boolean {
        val processName = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            activityManager?.runningAppProcesses
                ?.firstOrNull { it.pid == Process.myPid() }
                ?.processName
        }
        return processName == context.packageName
    }

    companion object {
        private const val TAG = "VelunaraApplication"
        @JvmField
        var instance: VelunaraApplication? = null

        @JvmStatic
        fun getInstance(): VelunaraApplication? = instance

        @JvmStatic
        fun getAppContext(): Context? = instance?.applicationContext ?: instance
    }
}
