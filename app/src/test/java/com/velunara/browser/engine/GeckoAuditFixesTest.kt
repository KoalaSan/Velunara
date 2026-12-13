package com.velunara.browser.engine

import android.content.Context
import android.content.SharedPreferences
import com.velunara.browser.browser.VelunaraAdBlockEngine
import com.velunara.browser.browser.VelunaraAdBlockMode
import com.velunara.browser.browser.rules.VelunaraBackTarget
import com.velunara.browser.browser.rules.VelunaraRootTabBackRules
import com.velunara.browser.engine.gecko.VelunaraAppLinksBridge
import com.velunara.browser.engine.gecko.VelunaraSessionRules
import com.velunara.browser.engine.gecko.VelunaraSiteColorScheme
import com.velunara.browser.privacy.VelunaraPrivacyHardening
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.browser.state.state.ContentState
import mozilla.components.browser.state.state.TabSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class GeckoAuditFixesTest {

    @Test
    fun `adblock whitelist rejects suffix spoofing while matching subdomains`() {
        val mockCtx = mock<Context>()
        val mockAppCtx = mock<Context>()
        val mockSp = mock<SharedPreferences>()
        whenever(mockCtx.applicationContext).thenReturn(mockAppCtx)
        whenever(mockAppCtx.getSharedPreferences(any(), any())).thenReturn(mockSp)
        whenever(mockSp.edit()).thenReturn(mock())
        VelunaraAdBlockEngine.clearPrivateSessionData()
        VelunaraAdBlockEngine.addDomainToWhitelist(mockCtx, "example.com", isPrivate = true)

        assertTrue(VelunaraAdBlockEngine.isDomainWhitelisted("example.com", isPrivate = true))
        assertTrue(VelunaraAdBlockEngine.isDomainWhitelisted("sub.example.com", isPrivate = true))
        assertFalse(VelunaraAdBlockEngine.isDomainWhitelisted("badexample.com", isPrivate = true))
        assertFalse(VelunaraAdBlockEngine.isDomainWhitelisted("phishing-example.com", isPrivate = true))

        VelunaraAdBlockEngine.clearPrivateSessionData()
    }

    @Test
    fun `fullscreen web content takes precedence in back rules`() {
        val target = VelunaraRootTabBackRules.decide(
            isOverlayShowing = false,
            isFullscreen = true,
            hasDialog = false,
            canGoBack = true,
            isHomePage = false,
            totalTabs = 3
        )
        assertEquals(VelunaraBackTarget.FULLSCREEN_VIDEO, target)
    }

    @Test
    fun `app links internal scheme classification handles view-source and external schemes`() {
        assertTrue(VelunaraAppLinksBridge.isInternalScheme("https://example.com"))
        assertTrue(VelunaraAppLinksBridge.isInternalScheme("view-source:https://example.com"))
        assertTrue(VelunaraAppLinksBridge.isInternalScheme("velunara://bookmarks"))
        assertFalse(VelunaraAppLinksBridge.isInternalScheme("intent://scan/#Intent;end"))
        assertFalse(VelunaraAppLinksBridge.isInternalScheme("mailto:test@example.com"))
        assertTrue(VelunaraAppLinksBridge.isExternalScheme("intent://scan/#Intent;end"))
    }

    @Test
    fun `privacy hardening respects hardened and strict defaults when fingerprint toggle unset`() {
        val spHardened = mock<SharedPreferences>()
        whenever(spHardened.getString(eq(VelunaraPrivacyHardening.PREF_PRIVACY_PROFILE), any())).thenReturn("HARDENED")
        whenever(spHardened.getBoolean(eq("sp_fingerprint_protection"), any())).thenAnswer { it.arguments[1] as Boolean }
        whenever(spHardened.getBoolean(eq(VelunaraPrivacyHardening.PREF_WEBRTC_LEAK_PROTECT), any())).thenAnswer { it.arguments[1] as Boolean }
        whenever(spHardened.contains(VelunaraPrivacyHardening.PREF_WEBRTC_LEAK_PROTECT)).thenReturn(true)

        assertTrue(VelunaraPrivacyHardening.isFingerprintingProtectionEnabled(spHardened))
        assertTrue(VelunaraPrivacyHardening.isWebRtcNoHostEnabled(spHardened))

        val spStandard = mock<SharedPreferences>()
        whenever(spStandard.getString(eq(VelunaraPrivacyHardening.PREF_PRIVACY_PROFILE), any())).thenReturn("STANDARD")
        whenever(spStandard.getBoolean(eq("sp_fingerprint_protection"), any())).thenAnswer { it.arguments[1] as Boolean }
        whenever(spStandard.getBoolean(eq(VelunaraPrivacyHardening.PREF_WEBRTC_LEAK_PROTECT), any())).thenAnswer { it.arguments[1] as Boolean }
        whenever(spStandard.contains(VelunaraPrivacyHardening.PREF_WEBRTC_LEAK_PROTECT)).thenReturn(false)

        assertFalse(VelunaraPrivacyHardening.isFingerprintingProtectionEnabled(spStandard))
        assertFalse(VelunaraPrivacyHardening.isWebRtcNoHostEnabled(spStandard))
    }

    @Test
    fun `site color scheme reads and maps per-domain overrides`() {
        val sp = mock<SharedPreferences>()
        whenever(sp.getString("sp_force_dark_example.com", VelunaraSiteColorScheme.FOLLOW)).thenReturn("dark")
        whenever(sp.getString("sp_force_dark_light.example", VelunaraSiteColorScheme.FOLLOW)).thenReturn("light")
        whenever(sp.getString("sp_force_dark_unset.example", VelunaraSiteColorScheme.FOLLOW)).thenReturn(VelunaraSiteColorScheme.FOLLOW)

        assertEquals(VelunaraSiteColorScheme.DARK, VelunaraSiteColorScheme.get(sp, "example.com"))
        assertEquals(VelunaraSiteColorScheme.LIGHT, VelunaraSiteColorScheme.get(sp, "light.example"))
        assertEquals(VelunaraSiteColorScheme.FOLLOW, VelunaraSiteColorScheme.get(sp, "unset.example"))
        assertNull(VelunaraSiteColorScheme.toGecko(VelunaraSiteColorScheme.FOLLOW))
    }

    @Test
    fun `session rules exclude ephemeral custom tab and pwa sessions`() {
        val normal = TabSessionState(id = "tab_1", content = ContentState(url = "https://example.com"))
        val custom = TabSessionState(id = "tab_custom_123", content = ContentState(url = "https://custom.example"))
        val pwa = TabSessionState(id = "pwa_456", content = ContentState(url = "https://pwa.example"))
        val state = BrowserState(tabs = listOf(normal, custom, pwa), selectedTabId = "tab_custom_123")

        assertTrue(VelunaraSessionRules.isEphemeralTabId("tab_custom_123"))
        assertTrue(VelunaraSessionRules.isEphemeralTabId("pwa_456"))
        assertFalse(VelunaraSessionRules.isEphemeralTabId("tab_1"))

        val filtered = VelunaraSessionRules.withoutEphemeralTabs(state, fallbackSelectedId = "tab_1")
        assertEquals(listOf("tab_1"), filtered.tabs.map { it.id })
        assertEquals("tab_1", filtered.selectedTabId)
    }

    @Test
    fun `adblock engine collects all domain mode overrides`() {
        val mockCtx = mock<Context>()
        val mockAppCtx = mock<Context>()
        val mockSp = mock<SharedPreferences>()
        whenever(mockCtx.applicationContext).thenReturn(mockAppCtx)
        whenever(mockAppCtx.getSharedPreferences(any(), any())).thenReturn(mockSp)
        whenever(mockSp.all).thenReturn(
            mapOf<String, Any?>(
                "sp_adblock_domain_mode_news.example" to VelunaraAdBlockMode.AGGRESSIVE.id,
                "unrelated_pref" to true
            )
        )

        val overrides = VelunaraAdBlockEngine.getAllDomainOverrides(mockCtx)
        assertEquals(mapOf("news.example" to VelunaraAdBlockMode.AGGRESSIVE.id), overrides)
    }
}
