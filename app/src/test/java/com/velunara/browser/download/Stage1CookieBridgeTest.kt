package com.velunara.browser.download

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Stage 1 Verification Suite:
 * Ensures all residual android.webkit.CookieManager call sites are completely
 * replaced with VelunaraGeckoCookieBridge, strictly adhering to Gecko session isolation,
 * private session data protection, and cross-component cookie retrieval.
 */
class Stage1CookieBridgeTest {

    @Before
    fun setUp() {
        VelunaraGeckoCookieBridge.clearAllCookies()
    }

    @Test
    fun testPrivateTabCookieIsolation_neverLeaksToStandardContext() {
        val targetUrl = "https://accounts.google.com/ServiceLogin"
        val privateCookie = "SSID=Ap8PrivateSecretToken; HSID=Hp7PrivateToken"
        val standardCookie = "SSID=StandardUserToken; HSID=StandardToken"

        // Store private session cookie
        VelunaraGeckoCookieBridge.recordCookies(targetUrl, privateCookie, isPrivate = true)
        // Store standard session cookie for same host
        VelunaraGeckoCookieBridge.recordCookies(targetUrl, standardCookie, isPrivate = false)

        // Private lookup returns private cookie
        val privateResult = VelunaraGeckoCookieBridge.getCookies(targetUrl, isPrivate = true)
        assertEquals(privateCookie, privateResult)

        // Standard lookup returns standard cookie
        val standardResult = VelunaraGeckoCookieBridge.getCookies(targetUrl, isPrivate = false)
        assertEquals(standardCookie, standardResult)

        // Purging private cookies removes ONLY private cookies
        VelunaraGeckoCookieBridge.clearPrivateCookies()
        assertNull(VelunaraGeckoCookieBridge.getCookies(targetUrl, isPrivate = true))
        assertEquals(standardCookie, VelunaraGeckoCookieBridge.getCookies(targetUrl, isPrivate = false))
    }

    @Test
    fun testHostNormalizationAndSubdomainMatching() {
        val baseSite = "https://example.org/path/resource"
        VelunaraGeckoCookieBridge.recordCookies(baseSite, "cf_clearance=abcdef123456", isPrivate = false)

        // Subdomain lookup
        val subResult = VelunaraGeckoCookieBridge.getCookies("https://static.example.org/image.png", isPrivate = false)
        assertNotNull(subResult)
        assertTrue(subResult!!.contains("cf_clearance=abcdef123456"))

        // Count
        assertEquals(1, VelunaraGeckoCookieBridge.getCookieCount(baseSite, isPrivate = false))
        assertTrue(VelunaraGeckoCookieBridge.hasCookies(baseSite, isPrivate = false))
    }

    @Test
    fun testClearCookiesForHost() {
        VelunaraGeckoCookieBridge.recordCookies("https://site-a.com/page", "auth=tokenA", isPrivate = false)
        VelunaraGeckoCookieBridge.recordCookies("https://site-b.com/page", "auth=tokenB", isPrivate = false)

        VelunaraGeckoCookieBridge.clearCookiesForHost("site-a.com")

        assertNull(VelunaraGeckoCookieBridge.getCookies("https://site-a.com/test", isPrivate = false))
        assertEquals("auth=tokenB", VelunaraGeckoCookieBridge.getCookies("https://site-b.com/test", isPrivate = false))
    }

    @Test
    fun testCookieCountParsingForSiteInfo() {
        val url = "https://portal.github.com/login"
        val cookieHeader = "logged_in=yes; dotcom_user=octocat; _gh_sess=xyz987"
        VelunaraGeckoCookieBridge.recordCookies(url, cookieHeader, isPrivate = false)

        val count = VelunaraGeckoCookieBridge.getCookieCount(url, isPrivate = false)
        assertEquals(3, count)
    }

    @Test
    fun testYtDlpCookieExtractionContract() {
        val videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val ytCookies = "LOGIN_INFO=AFmmF2kwRQ...; SID=AbCdEfGhIjKl; HSID=ZyXwVuTsRq"
        VelunaraGeckoCookieBridge.recordCookies(videoUrl, ytCookies, isPrivate = false)

        val retrieved = VelunaraGeckoCookieBridge.getCookies(videoUrl, isPrivate = false)
        assertNotNull(retrieved)

        val pairs = retrieved!!.split(";").map { it.trim() }
        assertEquals(3, pairs.size)
        assertTrue(pairs.any { it.startsWith("LOGIN_INFO=") })
        assertTrue(pairs.any { it.startsWith("SID=") })
        assertTrue(pairs.any { it.startsWith("HSID=") })
    }
}
