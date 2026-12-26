package com.velunara.browser.appicon

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import androidx.preference.PreferenceManager
import com.velunara.browser.R

/**
 * The launcher icons a user can pick in Settings > App Icon.
 *
 * Each entry maps to one `<activity-alias>` in AndroidManifest.xml (exactly one is enabled at a time and
 * owns the LAUNCHER entry), an adaptive icon in `mipmap-anydpi-v26`, and its own animated launch theme.
 * All of them take their colours from `@color/velunara_icon_*`, so Material You recolours the whole icon.
 */
enum class VelunaraAppIcon(
    val id: String,
    val aliasName: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    // Adaptive launcher icon (also used for the in-app picker preview).
    val launcherRes: Int,
    @StyleRes val splashTheme: Int,
    // Animated launch mark; the same drawable the system splash plays.
    @DrawableRes val introRes: Int,
) {
    BLOOM(
        "bloom", "com.velunara.browser.appicon.Bloom",
        R.string.app_icon_bloom, R.string.app_icon_bloom_desc,
        R.mipmap.velunara_launcher, R.style.Theme_Velunara_Splash_Bloom, R.drawable.ic_velunara_foreground
    ),
    ORBITAL(
        "orbital", "com.velunara.browser.appicon.Orbital",
        R.string.app_icon_orbital, R.string.app_icon_orbital_desc,
        R.mipmap.velunara_orbital, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_orbital_foreground
    ),
    EGIRL(
        "egirl", "com.velunara.browser.appicon.Egirl",
        R.string.app_icon_egirl, R.string.app_icon_egirl_desc,
        R.mipmap.velunara_egirl, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_egirl_foreground
    ),
    GOTICO(
        "gotico", "com.velunara.browser.appicon.Gotico",
        R.string.app_icon_gotico, R.string.app_icon_gotico_desc,
        R.mipmap.velunara_gotico, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_gotico_foreground
    ),
    ANIME(
        "anime", "com.velunara.browser.appicon.Anime",
        R.string.app_icon_anime, R.string.app_icon_anime_desc,
        R.mipmap.velunara_anime, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_anime_foreground
    ),
    MINIMAL(
        "minimal", "com.velunara.browser.appicon.Minimal",
        R.string.app_icon_minimal, R.string.app_icon_minimal_desc,
        R.mipmap.velunara_minimal, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_minimal_foreground
    ),
    Y2K(
        "y2k", "com.velunara.browser.appicon.Y2k",
        R.string.app_icon_y2k, R.string.app_icon_y2k_desc,
        R.mipmap.velunara_y2k, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_y2k_foreground
    ),
    AMOLED(
        "amoled", "com.velunara.browser.appicon.Amoled",
        R.string.app_icon_amoled, R.string.app_icon_amoled_desc,
        R.mipmap.velunara_amoled, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_amoled_foreground
    ),
    NEON(
        "neon", "com.velunara.browser.appicon.Neon",
        R.string.app_icon_neon, R.string.app_icon_neon_desc,
        R.mipmap.velunara_neon, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_neon_foreground
    ),
    LUNAR(
        "lunar", "com.velunara.browser.appicon.Lunar",
        R.string.app_icon_lunar, R.string.app_icon_lunar_desc,
        R.mipmap.velunara_lunar, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_lunar_foreground
    ),
    ROSE(
        "rose", "com.velunara.browser.appicon.Rose",
        R.string.app_icon_rose, R.string.app_icon_rose_desc,
        R.mipmap.velunara_rose, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_rose_foreground
    ),
    ICE(
        "ice", "com.velunara.browser.appicon.Ice",
        R.string.app_icon_ice, R.string.app_icon_ice_desc,
        R.mipmap.velunara_ice, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_ice_foreground
    ),
    CHROME(
        "chrome", "com.velunara.browser.appicon.Chrome",
        R.string.app_icon_chrome, R.string.app_icon_chrome_desc,
        R.mipmap.velunara_chrome, R.style.Theme_Velunara_Splash_Bloom, R.drawable.velunara_chrome_foreground
    );

    companion object {
        // Flat Bloom is the default and the only alias that is enabled in the manifest.
        val DEFAULT = BLOOM

        fun fromId(id: String?): VelunaraAppIcon = values().firstOrNull { it.id == id } ?: DEFAULT
    }
}

// Reads and switches the launcher icon, and keeps the launch (splash) animation in step with it.
object VelunaraAppIcons {

    private const val PREF_SPLASH_SYNCED = "sp_app_icon_splash_synced"
    private const val PREF_SPLASH_VERSION = "sp_app_icon_splash_version"
    const val PREF_PENDING_APP_ICON = "sp_pending_app_icon"
    // Bump to force every install to re-apply the splash theme once after an update.
    private const val SPLASH_VERSION = 2

    private fun component(context: Context, icon: VelunaraAppIcon) =
        ComponentName(context.packageName, icon.aliasName)

    @JvmStatic
    fun pending(sp: android.content.SharedPreferences): VelunaraAppIcon? {
        val pendingId = sp.getString(PREF_PENDING_APP_ICON, null)?.takeIf { it.isNotBlank() } ?: return null
        return VelunaraAppIcon.fromId(pendingId)
    }

    @JvmStatic
    fun pending(context: Context): VelunaraAppIcon? =
        pending(PreferenceManager.getDefaultSharedPreferences(context))

    @JvmStatic
    fun queueIconChange(
        sp: android.content.SharedPreferences,
        activeIcon: VelunaraAppIcon,
        selectedIcon: VelunaraAppIcon
    ): Boolean {
        return if (selectedIcon == activeIcon) {
            sp.edit().remove(PREF_PENDING_APP_ICON).apply()
            false
        } else {
            sp.edit().putString(PREF_PENDING_APP_ICON, selectedIcon.id).apply()
            true
        }
    }

    @JvmStatic
    fun queueIconChange(context: Context, selectedIcon: VelunaraAppIcon): Boolean {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        return queueIconChange(sp, current(context), selectedIcon)
    }

    /**
     * Pure/injectable pending-icon applier used on lifecycle stop/backgrounding and in unit tests.
     * Clears [PREF_PENDING_APP_ICON] once the alias matches or [applyAlias] succeeds.
     */
    @JvmStatic
    fun applyPending(
        sp: android.content.SharedPreferences,
        activeIcon: VelunaraAppIcon,
        applyAlias: (VelunaraAppIcon) -> Boolean,
        onApplied: ((VelunaraAppIcon) -> Unit)? = null
    ): VelunaraAppIcon? {
        val target = pending(sp) ?: return null
        if (target == activeIcon) {
            sp.edit().remove(PREF_PENDING_APP_ICON).apply()
            onApplied?.invoke(target)
            return null
        }
        if (!applyAlias(target)) return null
        sp.edit().remove(PREF_PENDING_APP_ICON).apply()
        onApplied?.invoke(target)
        return target
    }

    /**
     * Applies any queued [PREF_PENDING_APP_ICON] alias swap with DONT_KILL_APP and updates the
     * system splash theme for the new icon. Safe to call repeatedly from ProcessLifecycleOwner ON_STOP
     * and MainActivity.onStop.
     */
    @JvmStatic
    @JvmOverloads
    fun applyPendingIfNeeded(context: Context, activity: Activity? = findActivity(context)): VelunaraAppIcon? {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        return applyPending(
            sp = sp,
            activeIcon = current(context),
            applyAlias = { icon -> apply(context, icon) },
            onApplied = { icon ->
                activity?.let { syncSplashTheme(it, icon, force = true) }
            }
        )
    }

    private const val PREF_ICON_ASSET_VERSION = "sp_app_icon_asset_version"
    // Bump when the default launcher artwork changes: installs that predate the change may have a
    // stale enabled alias (or none) persisted in PackageManager, which keeps showing the old logo
    // on the home screen even though the manifest default changed. One-time reset to DEFAULT.
    private const val ICON_ASSET_VERSION = 4

    @JvmStatic
    fun ensureDefaultIconIfStale(context: Context) {
        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        if (sp.getInt(PREF_ICON_ASSET_VERSION, 0) >= ICON_ASSET_VERSION) return
        apply(context, VelunaraAppIcon.DEFAULT)
        sp.edit().putInt(PREF_ICON_ASSET_VERSION, ICON_ASSET_VERSION).apply()
    }

    // The icon that is currently enabled. PackageManager is the source of truth (not a preference), so this stays correct after backups, restores and reinstalls.
    @JvmStatic
    fun current(context: Context): VelunaraAppIcon {
        val pm = context.packageManager
        val states = VelunaraAppIcon.values().associateWith { icon ->
            runCatching { pm.getComponentEnabledSetting(component(context, icon)) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        states.entries.firstOrNull { it.value == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }
            ?.let { return it.key }
        // Nothing explicitly enabled: the manifest default (Bloom) is the live one.
        return VelunaraAppIcon.DEFAULT
    }

    /**
     * Enables [icon] and disables the others. The new alias is enabled first so there is never a moment
     * without a launcher entry. DONT_KILL_APP keeps Velunara running (and the current tabs alive).
     */
    @JvmStatic
    fun apply(context: Context, icon: VelunaraAppIcon): Boolean {
        val pm = context.packageManager
        return try {
            pm.setComponentEnabledSetting(
                component(context, icon),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            VelunaraAppIcon.values().filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(
                    component(context, it),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Android 13+ lets an app choose the theme (and so the animated icon) of its NEXT cold-start splash.
     * The manifest theme cannot differ per activity-alias, so this is how each icon gets its own intro.
     * On Android 12 the default Bloom animation is always used; before 12 the compat splash shows the
     * static Bloom mark.
     */
    @JvmStatic
    @JvmOverloads
    fun syncSplashTheme(activity: Activity, icon: VelunaraAppIcon = current(activity), force: Boolean = false) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val sp = PreferenceManager.getDefaultSharedPreferences(activity)
        // The pref alone is not trusted: a restore/reinstall resets the system-side theme while the pref
        // survives, so the theme is re-applied when forced or after an app update (SPLASH_VERSION).
        if (!force && sp.getString(PREF_SPLASH_SYNCED, null) == icon.id &&
            sp.getInt(PREF_SPLASH_VERSION, 0) == SPLASH_VERSION) return
        runCatching {
            activity.splashScreen.setSplashScreenTheme(icon.splashTheme)
            sp.edit().putString(PREF_SPLASH_SYNCED, icon.id).putInt(PREF_SPLASH_VERSION, SPLASH_VERSION).apply()
        }
    }

    @JvmStatic
    fun findActivity(context: Context): Activity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}
