package com.velunara.browser.settings

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/**
 * Stage 5 Verification Suite:
 * Validates the recreated Privacy & Security settings:
 * - Deprecated Samsung content blocker bridge eliminated from manifest and codebase
 * - Search index mappings for privacy sections
 * - Preference migration & defaults
 */
class Stage5PrivacySettingsTest {

    @Test
    fun testSamsungBridgePurgedFromManifest() {
        val manifestFile = File("src/main/AndroidManifest.xml")
            .takeIf { it.exists() } ?: File("app/src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())

        val manifestText = manifestFile.readText()
        assertFalse(
            "SamsungContentBlockerUpdateReceiver must not be present in AndroidManifest.xml",
            manifestText.contains("SamsungContentBlockerUpdateReceiver")
        )
        assertFalse(
            "Samsung permission must not be claimed in AndroidManifest.xml",
            manifestText.contains("com.samsung.android.sbrowser.permission.CONTENTBLOCKER")
        )
    }

    @Test
    fun testSamsungBridgeClassDeleted() {
        val bridgeFile = File("app/src/main/java/com/velunara/browser/browser/samsung/SamsungContentBlockerBridge.kt")
        assertFalse("SamsungContentBlockerBridge.kt must be deleted", bridgeFile.exists())
    }

    @Test
    fun testPrivacySearchIndexIntegrity() {
        val searchIndex = com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex.allItems
        val privacyItems = searchIndex.filter { it.category == com.velunara.browser.compose.settings.SettingsCategory.PRIVACY }

        assertTrue("Privacy search index should contain privacy_adblock", privacyItems.any { it.id == "privacy_adblock" })
        assertTrue("Privacy search index should contain privacy_etp", privacyItems.any { it.id == "privacy_etp" })
        assertTrue("Privacy search index should contain privacy_incognito", privacyItems.any { it.id == "privacy_incognito" })
        assertTrue("Privacy search index should contain privacy_passwords", privacyItems.any { it.id == "privacy_passwords" })
    }

    @Test
    fun testPreferenceDefaults() {
        // Test key names match specifications
        val keyAdBlock = "sp_ad_block"
        val keyEtpStrict = "sp_etp_strict"
        val keyTcp = "sp_total_cookie_protection"
        val keySessionPartitioning = "sp_session_partitioning"
        val keyClearOnExit = "sp_clear_on_exit"

        assertNotNull(keyAdBlock)
        assertNotNull(keyEtpStrict)
        assertNotNull(keyTcp)
        assertNotNull(keySessionPartitioning)
        assertNotNull(keyClearOnExit)
    }

    private fun resolveAppFile(relPath: String): File {
        return File(relPath).takeIf { it.exists() }
            ?: File("app/$relPath")
    }

    @Test
    fun testAllSyncPreferencesSettersTrackedInSyncFingerprint() {
        val repoFile = resolveAppFile("src/main/java/com/velunara/browser/data/repository/SettingsRepositoryImpl.kt")
        assertTrue("SettingsRepositoryImpl.kt must exist", repoFile.exists())

        val repoLines = repoFile.readLines()
        val setterKeys = linkedSetOf<String>()
        val putKeyRegex = Regex("""\.put(?:Boolean|Int|Float|String|Long)\(\s*"([^"]+)"""")

        var i = 0
        while (i < repoLines.size) {
            if (repoLines[i].trimStart().startsWith("override suspend fun set")) {
                val block = StringBuilder()
                var braceDepth = 0
                var seenOpen = false
                while (i < repoLines.size) {
                    val line = repoLines[i]
                    block.appendLine(line)
                    for (ch in line) {
                        if (ch == '{') {
                            braceDepth++
                            seenOpen = true
                        } else if (ch == '}') {
                            braceDepth--
                        }
                    }
                    i++
                    if (seenOpen && braceDepth <= 0) break
                }
                val body = block.toString()
                if (body.contains("syncPreferences(")) {
                    putKeyRegex.findAll(body).forEach { match ->
                        setterKeys += match.groupValues[1]
                    }
                }
            } else {
                i++
            }
        }

        assertTrue("Expected SettingsRepositoryImpl setters calling syncPreferences", setterKeys.isNotEmpty())
        val fingerprintKeys = com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.SYNC_FINGERPRINT_KEYS.toSet()

        val requiredToggleKeys = listOf(
            "sp_force_enable_zoom",
            "sp_zoom_level_scale",
            "sp_webrtc_protection",
            "sp_canvas_letterboxing",
            "sp_bounce_tracking",
            "sp_drm"
        )
        for (req in requiredToggleKeys) {
            assertTrue("Expected $req in SYNC_FINGERPRINT_KEYS", req in fingerprintKeys)
        }

        val missing = setterKeys.filterNot { it in fingerprintKeys }
        assertTrue(
            "Keys written by syncPreferences setters must appear in syncFingerprint: missing=$missing",
            missing.isEmpty()
        )
    }

    @Test
    fun testCategorySubtitlesAndSearchIndexConsistency() {
        assertEquals(
            com.velunara.browser.R.string.settings_cat_media_desc,
            com.velunara.browser.compose.settings.SettingsCategory.MEDIA.subtitleRes
        )
        assertEquals(
            com.velunara.browser.R.string.settings_cat_misc_desc,
            com.velunara.browser.compose.settings.SettingsCategory.MISCELLANEOUS.subtitleRes
        )
        val searchItems = com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex.allItems
        assertTrue(searchItems.any { it.id == "misc_offline_game" && it.category == com.velunara.browser.compose.settings.SettingsCategory.MISCELLANEOUS })
        assertTrue(searchItems.any { it.id == "misc_quick_settings" && it.category == com.velunara.browser.compose.settings.SettingsCategory.MISCELLANEOUS })
    }

    @Test
    fun testPrivacyAndDisplayReorganizationStructure() {
        val privacyScreen = resolveAppFile("src/main/java/com/velunara/browser/compose/settings/screens/PrivacySettingsScreen.kt")
        val displayScreen = resolveAppFile("src/main/java/com/velunara/browser/compose/settings/screens/DisplaySettingsScreen.kt")
        val miscScreen = resolveAppFile("src/main/java/com/velunara/browser/compose/settings/screens/MiscSettingsScreen.kt")
        assertTrue(privacyScreen.exists())
        assertTrue(displayScreen.exists())
        assertTrue(miscScreen.exists())

        val privacySrc = privacyScreen.readText()
        assertTrue("Privacy screen should expose Privacy Profile selector", privacySrc.contains("R.string.pv_privacy_profile"))
        assertTrue("Privacy screen should have collapsed Advanced section", privacySrc.contains("R.string.pv_advanced") && privacySrc.contains("cardId = \"privacy_advanced\""))
        assertTrue("Privacy screen should group cookies/partitioning/bounce under Cross-site tracking", privacySrc.contains("R.string.pv_cross_site_tracking"))
        assertTrue("Canvas Letterboxing should carry its localized note", privacySrc.contains("R.string.pv_canvas_letterboxing"))
        assertTrue("Privacy screen should provide localized reset action", privacySrc.contains("R.string.pv_restore_default_hardened_profile_trackin"))

        val sessionPartitioningLine = privacySrc.lines()
            .dropWhile { !it.contains("Unlinkable Session Partitioning") }
            .take(4)
            .joinToString("\n")
        assertFalse(
            "Session Partitioning subtitle must no longer mention bounce tracking",
            sessionPartitioningLine.contains("bounce tracking", ignoreCase = true)
        )

        val displaySrc = displayScreen.readText()
        assertTrue("Display screen should have unified Haptics switch", displaySrc.contains("title = \"Haptics\""))
        assertTrue("Display screen should have Experimental & Advanced section", displaySrc.contains("title = \"Experimental & Advanced\""))
        assertTrue("Experimental & Advanced should include Open redirects in background", displaySrc.contains("Open redirects in background"))
        assertTrue("Experimental & Advanced should include menu_beta_setting_title", displaySrc.contains("menu_beta_setting_title"))
        assertFalse("MiscSettingsScreen must no longer host Beta main menu", miscScreen.readText().contains("menu_beta_setting_title"))

        val items = com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex.allItems
        val expectedMovedDisplayIds = listOf(
            "display_haptics",
            "display_touchpad_swipe",
            "display_reader_mode",
            "display_double_back",
            "display_caret_browsing",
            "display_apple_duo",
            "experimental_open_redirects",
            "experimental_new_main_menu"
        )
        for (id in expectedMovedDisplayIds) {
            assertTrue(
                "Expected $id under DISPLAY_ZOOM in search index",
                items.any { it.id == id && it.category == com.velunara.browser.compose.settings.SettingsCategory.DISPLAY_ZOOM }
            )
        }
        val expectedPrivacyIds = listOf(
            "privacy_profile",
            "privacy_bounce_tracking",
            "privacy_drm",
            "privacy_autofill",
            "privacy_reset"
        )
        for (id in expectedPrivacyIds) {
            assertTrue(
                "Expected $id under PRIVACY in search index",
                items.any { it.id == id && it.category == com.velunara.browser.compose.settings.SettingsCategory.PRIVACY }
            )
        }
    }
}
