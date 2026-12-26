package com.velunara.browser.feedback

import android.content.SharedPreferences
import com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex
import com.velunara.browser.compose.settings.SettingsCategory
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for [VelunaraFeedbackManager]:
 * - Auto-prompt cadence eligibility (launch count, install age, cooldown, max prompts, opt-out, already rated)
 * - Star rating routing (1..3 vs 4..5) and diagnostic feedback body formatting
 * - GitHub stargazer REST response parsing & cache TTL
 * - Settings search index entries for Play Store rating, GitHub stars, and feedback
 */
class VelunaraFeedbackManagerTest {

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

    @Test
    fun autoPromptRequiresLaunchCountAgeCooldownAndNoOptOut() {
        val sp = FakePreferences()
        val t0 = 1_700_000_000_000L

        // Fewer than MIN_LAUNCH_COUNT launches -> false
        repeat(VelunaraFeedbackManager.MIN_LAUNCH_COUNT - 1) {
            VelunaraFeedbackManager.recordLaunch(sp, t0)
        }
        val afterMinAge = t0 + VelunaraFeedbackManager.MIN_INSTALL_AGE_MS + 1000L
        assertFalse(VelunaraFeedbackManager.shouldAutoPrompt(sp, afterMinAge))

        // Hit MIN_LAUNCH_COUNT, still within MIN_INSTALL_AGE_MS -> false
        VelunaraFeedbackManager.recordLaunch(sp, t0 + 1000L)
        assertFalse(VelunaraFeedbackManager.shouldAutoPrompt(sp, t0 + 1000L))

        // Past MIN_INSTALL_AGE_MS with enough launches -> true
        assertTrue(VelunaraFeedbackManager.shouldAutoPrompt(sp, afterMinAge))

        // After marking shown, cooldown blocks immediate re-prompt
        VelunaraFeedbackManager.markPromptShown(sp, afterMinAge)
        assertFalse(VelunaraFeedbackManager.shouldAutoPrompt(sp, afterMinAge + 1000L))

        // Past 14d cooldown -> eligible again
        val afterCooldown = afterMinAge + VelunaraFeedbackManager.PROMPT_COOLDOWN_MS + 1000L
        assertTrue(VelunaraFeedbackManager.shouldAutoPrompt(sp, afterCooldown))

        // Opt-out blocks future prompts forever
        VelunaraFeedbackManager.markOptOut(sp)
        assertFalse(VelunaraFeedbackManager.shouldAutoPrompt(sp, afterCooldown + VelunaraFeedbackManager.PROMPT_COOLDOWN_MS))
    }

    @Test
    fun autoPromptStopsAfterPlayRatedOrLifetimePromptCap() {
        val sp = FakePreferences()
        val t0 = 1_700_000_000_000L
        repeat(VelunaraFeedbackManager.MIN_LAUNCH_COUNT) {
            VelunaraFeedbackManager.recordLaunch(sp, t0)
        }
        val eligibleAt = t0 + VelunaraFeedbackManager.MIN_INSTALL_AGE_MS + 1000L
        assertTrue(VelunaraFeedbackManager.shouldAutoPrompt(sp, eligibleAt))

        VelunaraFeedbackManager.markPlayRated(sp, 5)
        assertFalse(VelunaraFeedbackManager.shouldAutoPrompt(sp, eligibleAt))
        assertEquals(5, sp.getInt(VelunaraFeedbackManager.PREF_LAST_STAR_RATING, 0))

        // Reset rated flag and hit lifetime cap (MAX_LIFETIME_PROMPTS)
        sp.edit().putBoolean(VelunaraFeedbackManager.PREF_PLAY_RATED, false)
            .putInt(VelunaraFeedbackManager.PREF_PROMPT_COUNT, VelunaraFeedbackManager.MAX_LIFETIME_PROMPTS)
            .apply()
        assertFalse(
            VelunaraFeedbackManager.shouldAutoPrompt(
                sp,
                eligibleAt + VelunaraFeedbackManager.PROMPT_COOLDOWN_MS * 10
            )
        )
    }

    @Test
    fun starRoutingAndDiagnosticFeedbackFormatting() {
        assertFalse(VelunaraFeedbackManager.isPositiveRating(1))
        assertFalse(VelunaraFeedbackManager.isPositiveRating(2))
        assertFalse(VelunaraFeedbackManager.isPositiveRating(3))
        assertTrue(VelunaraFeedbackManager.isPositiveRating(4))
        assertTrue(VelunaraFeedbackManager.isPositiveRating(5))

        val body = VelunaraFeedbackManager.buildDiagnosticFeedbackBody(
            verName = "4.9",
            verCode = 490,
            stars = 2,
            userComment = "Tab strip flickers",
            buildType = "release",
            osRelease = "15",
            sdkInt = 35,
            manufacturer = "Google",
            model = "Pixel 9"
        )
        assertTrue(body.contains("Tab strip flickers"))
        assertTrue(body.contains("Rating: 2 / 5 stars"))
        assertTrue(body.contains("App Version: 4.9 (490)"))
    }

    @Test
    fun githubStarsParserAndCacheTtl() {
        val sampleJson = """{"id": 123, "name": "velunara", "stargazers_count": 482, "forks_count": 19}"""
        assertEquals(482, VelunaraFeedbackManager.parseGitHubStarsCount(sampleJson))
        assertNull(VelunaraFeedbackManager.parseGitHubStarsCount("{}"))
        assertNull(VelunaraFeedbackManager.parseGitHubStarsCount(null))

        val sp = FakePreferences()
        val now = 1_700_000_000_000L
        VelunaraFeedbackManager.cacheGitHubStars(sp, 482, now)
        assertEquals(482, VelunaraFeedbackManager.cachedGitHubStars(sp))
        assertTrue(VelunaraFeedbackManager.isGitHubStarsCacheFresh(sp, now + 1000L))
        assertFalse(
            VelunaraFeedbackManager.isGitHubStarsCacheFresh(
                sp,
                now + VelunaraFeedbackManager.GITHUB_STARS_CACHE_TTL_MS + 1L
            )
        )
    }

    @Test
    fun searchIndexExposesPlayStoreGitHubStarsAndFeedbackUnderAbout() {
        val items = VelunaraSettingsSearchIndex.allItems
        assertTrue(items.any { it.id == "about_rate_play_store" && it.category == SettingsCategory.ABOUT })
        assertTrue(items.any { it.id == "about_star_github" && it.category == SettingsCategory.ABOUT })
        assertTrue(items.any { it.id == "about_send_feedback" && it.category == SettingsCategory.ABOUT })
    }
}
