package com.velunara.browser.appicon

import android.content.SharedPreferences
import com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex
import com.velunara.browser.compose.settings.SettingsCategory
import com.velunara.browser.compose.splash.VelunaraSplashState
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for launch style migration (`sp_app_launch_animation` -> `sp_launch_style`),
 * `VelunaraSplashState.shouldPlayLaunchSplash`, and deferred pending-icon application on stop.
 */
class LaunchAndAppIconTest {

    private class FakePreferences : SharedPreferences {
        private val map = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (map[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = linkedMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = REMOVE_SENTINEL
            }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) map.clear()
                for ((k, v) in pending) {
                    if (v === REMOVE_SENTINEL) map.remove(k) else map[k] = v
                }
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private companion object {
            val REMOVE_SENTINEL = Any()
        }
    }

    @Before
    fun resetSplashState() {
        VelunaraSplashState.hasShownThisSession = false
        VelunaraSplashState.hasTriggeredLaunchRippleThisSession = false
        VelunaraSplashState.splashActive.value = false
    }

    @Test
    fun legacyLaunchAnimationTrueMigratesOnceToQuantum() {
        val sp = FakePreferences().apply {
            edit().putBoolean(VelunaraSplashState.PREF_LEGACY_APP_LAUNCH_ANIMATION, true).apply()
        }

        val resolved = VelunaraSplashState.resolveLaunchStyle(sp)
        assertEquals(VelunaraSplashState.STYLE_QUANTUM, resolved)
        assertEquals(VelunaraSplashState.STYLE_QUANTUM, sp.getString(VelunaraSplashState.PREF_LAUNCH_STYLE, null))

        // Flipping legacy key afterwards must not re-trigger migration once sp_launch_style exists
        sp.edit().putBoolean(VelunaraSplashState.PREF_LEGACY_APP_LAUNCH_ANIMATION, false).apply()
        assertEquals(VelunaraSplashState.STYLE_QUANTUM, VelunaraSplashState.resolveLaunchStyle(sp))
    }

    @Test
    fun legacyLaunchAnimationFalseMigratesOnceToIntro() {
        val sp = FakePreferences().apply {
            edit().putBoolean(VelunaraSplashState.PREF_LEGACY_APP_LAUNCH_ANIMATION, false).apply()
        }

        val resolved = VelunaraSplashState.resolveLaunchStyle(sp)
        assertEquals(VelunaraSplashState.STYLE_INTRO, resolved)
        assertEquals(VelunaraSplashState.STYLE_INTRO, sp.getString(VelunaraSplashState.PREF_LAUNCH_STYLE, null))
    }

    @Test
    fun shouldPlayLaunchSplashOnlyWhenQuantumAndNotShownThisSession() {
        val quantumSp = FakePreferences().apply {
            edit().putString(VelunaraSplashState.PREF_LAUNCH_STYLE, VelunaraSplashState.STYLE_QUANTUM).apply()
        }
        VelunaraSplashState.hasShownThisSession = false
        assertTrue(VelunaraSplashState.shouldPlayLaunchSplash(quantumSp))

        VelunaraSplashState.hasShownThisSession = true
        assertFalse(VelunaraSplashState.shouldPlayLaunchSplash(quantumSp))

        val introSp = FakePreferences().apply {
            edit().putString(VelunaraSplashState.PREF_LAUNCH_STYLE, VelunaraSplashState.STYLE_INTRO).apply()
        }
        VelunaraSplashState.hasShownThisSession = false
        assertFalse(VelunaraSplashState.shouldPlayLaunchSplash(introSp))

        VelunaraSplashState.hasShownThisSession = true
        assertFalse(VelunaraSplashState.shouldPlayLaunchSplash(introSp))
    }

    @Test
    fun pendingIconQueuesReselectClearsAndAppliesOnStop() {
        val sp = FakePreferences()
        val active = VelunaraAppIcon.BLOOM

        // Queue Orbital instead of applying immediately. Orbital is a real icon entry.
        assertTrue(VelunaraAppIcons.queueIconChange(sp, active, VelunaraAppIcon.ORBITAL))
        assertEquals(VelunaraAppIcon.ORBITAL.id, sp.getString(VelunaraAppIcons.PREF_PENDING_APP_ICON, null))
        assertEquals(VelunaraAppIcon.ORBITAL, VelunaraAppIcons.pending(sp))

        // Re-selecting the active icon clears sp_pending_app_icon
        assertFalse(VelunaraAppIcons.queueIconChange(sp, active, VelunaraAppIcon.BLOOM))
        assertNull(sp.getString(VelunaraAppIcons.PREF_PENDING_APP_ICON, null))
        assertNull(VelunaraAppIcons.pending(sp))

        // Queue Ice and simulate ON_STOP / stop apply
        VelunaraAppIcons.queueIconChange(sp, active, VelunaraAppIcon.ICE)
        var appliedIcon: VelunaraAppIcon? = null
        var syncedIcon: VelunaraAppIcon? = null

        val result = VelunaraAppIcons.applyPending(
            sp = sp,
            activeIcon = active,
            applyAlias = { icon ->
                appliedIcon = icon
                true
            },
            onApplied = { icon ->
                syncedIcon = icon
            }
        )

        assertEquals(VelunaraAppIcon.ICE, result)
        assertEquals(VelunaraAppIcon.ICE, appliedIcon)
        assertEquals(VelunaraAppIcon.ICE, syncedIcon)
        assertNull(sp.getString(VelunaraAppIcons.PREF_PENDING_APP_ICON, null))
    }

    @Test
    fun failedPendingIconApplyRetainsPendingPref() {
        val sp = FakePreferences()
        VelunaraAppIcons.queueIconChange(sp, VelunaraAppIcon.BLOOM, VelunaraAppIcon.ORBITAL)

        val result = VelunaraAppIcons.applyPending(
            sp = sp,
            activeIcon = VelunaraAppIcon.BLOOM,
            applyAlias = { false }
        )

        assertNull(result)
        assertEquals(VelunaraAppIcon.ORBITAL.id, sp.getString(VelunaraAppIcons.PREF_PENDING_APP_ICON, null))
    }

    @Test
    fun searchIndexRoutesLaunchStyleAndRippleToAppIconCategory() {
        val items = VelunaraSettingsSearchIndex.allItems
        assertTrue(items.any { it.id == "app_icon_intro" && it.category == SettingsCategory.APP_ICON })
        assertTrue(items.any { it.id == "app_icon_ripple" && it.category == SettingsCategory.APP_ICON })
    }
}
