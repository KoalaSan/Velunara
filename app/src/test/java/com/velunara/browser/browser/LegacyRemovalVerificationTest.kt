package com.velunara.browser.browser

import com.velunara.browser.engine.gecko.VelunaraEngineBridge
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.mock

/**
 * Unit tests for Stage 5: Legacy Removal Verification
 *
 * Verifies that:
 * 1. VelunaraGeckoView and BrowserWebViewController have been completely deleted.
 * 2. VelunaraEngineBridge provides the extracted static utilities (profile, user-agent, browser controller ref).
 * 3. VelunaraTabViewController exposes the complete consolidated tab contract (clearWebSelection, loadDataWithBaseURL, etc.).
 * 4. BrowserActivity has removed legacy activeGeckoView static references and VelunaraGeckoView branches.
 */
class LegacyRemovalVerificationTest {

    @Test
    fun `legacy VelunaraGeckoView is deleted from codebase`() {
        var classFound = false
        try {
            Class.forName("com.velunara.browser.view.VelunaraGeckoView")
            classFound = true
        } catch (_: ClassNotFoundException) {
            classFound = false
        }
        assertFalse("VelunaraGeckoView must be completely deleted from codebase", classFound)
    }

    @Test
    fun `legacy BrowserWebViewController is deleted from codebase`() {
        var classFound = false
        try {
            Class.forName("com.velunara.browser.controller.BrowserWebViewController")
            classFound = true
        } catch (_: ClassNotFoundException) {
            classFound = false
        }
        assertFalse("BrowserWebViewController must be completely deleted from codebase", classFound)
    }

    @Test
    fun `velunara engine bridge provides extracted desktop user agent`() {
        val mockContext = mock<android.content.Context>()
        val ua = VelunaraEngineBridge.getDerivedDesktopUserAgent(mockContext)
        assertTrue("Desktop user agent must contain Gecko/Firefox token", ua.contains("Gecko/") || ua.contains("Firefox/"))
        assertTrue("Desktop user agent must declare desktop platform", ua.contains("X11") || ua.contains("Linux"))
    }

    @Test
    fun `velunara engine bridge manages browser controller reference`() {
        val mockController = mock<BrowserController>()
        VelunaraEngineBridge.setBrowserController(mockController)
        assertSame("BrowserController must be retrievable from VelunaraEngineBridge", mockController, VelunaraEngineBridge.getBrowserController())
        VelunaraEngineBridge.setBrowserController(null)
        assertNull("BrowserController reference must be clearable", VelunaraEngineBridge.getBrowserController())
    }

    @Test
    fun `velunara tab view controller declares required consolidated methods`() {
        val tabClass = VelunaraTabViewController::class.java
        val methodNames = tabClass.declaredMethods.map { it.name }.toSet()

        assertTrue("Must declare loadDataWithBaseURL", methodNames.contains("loadDataWithBaseURL"))
        assertTrue("Must declare clearWebSelection", methodNames.contains("clearWebSelection"))
        assertTrue("Must declare canClearSelection", methodNames.contains("canClearSelection"))
        assertTrue("Must declare captureVideoHandoffState", methodNames.contains("captureVideoHandoffState"))
        assertTrue("Must declare setProfileChanged", methodNames.contains("setProfileChanged"))
        assertTrue("Must declare reloadBypassCache", methodNames.contains("reloadBypassCache"))
    }

    @Test
    fun `browser activity no longer declares activeGeckoView of legacy type`() {
        val actClass = com.velunara.browser.activity.MainActivity::class.java
        val field = actClass.declaredFields.firstOrNull { it.name == "activeGeckoView" }
        assertNull("activeGeckoView field must be removed from MainActivity", field)
    }
}
