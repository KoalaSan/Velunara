package com.velunara.browser.download

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for Download Consolidation Stage A:
 * Cookies, Headers & Registry Persistence
 */
class DownloadStageATest {

    @Before
    fun setUp() {
        VelunaraGeckoCookieBridge.clearAllCookies()
        VelunaraDownloadHeaderRegistry.clearPrivateHeaders()
    }

    @Test
    fun testGeckoCookieBridge_StandardCookieRecordingAndLookup() {
        VelunaraGeckoCookieBridge.recordCookies("https://example.com/file.zip", "session=abc12345; auth=token987", isPrivate = false)

        // Exact match
        val cookies = VelunaraGeckoCookieBridge.getCookies("https://example.com/download/asset", isPrivate = false)
        assertNotNull(cookies)
        assertTrue(cookies!!.contains("session=abc12345"))

        // Subdomain / www match
        val wwwCookies = VelunaraGeckoCookieBridge.getCookies("https://www.example.com/asset", isPrivate = false)
        assertNotNull(wwwCookies)
        assertTrue(wwwCookies!!.contains("auth=token987"))

        // Unrelated host should return null
        val otherCookies = VelunaraGeckoCookieBridge.getCookies("https://different-domain.org/asset", isPrivate = false)
        assertNull(otherCookies)
    }

    @Test
    fun testGeckoCookieBridge_PrivateCookieIsolation() {
        // Record cookie in private session
        VelunaraGeckoCookieBridge.recordCookies("https://secure.example.com/private", "private_token=secret123", isPrivate = true)

        // Should be found in private lookup
        val privateLookup = VelunaraGeckoCookieBridge.getCookies("https://secure.example.com/data", isPrivate = true)
        assertEquals("private_token=secret123", privateLookup)

        // MUST NEVER be visible to standard session lookup
        val standardLookup = VelunaraGeckoCookieBridge.getCookies("https://secure.example.com/data", isPrivate = false)
        assertNull(standardLookup)

        // Clear private cookies
        VelunaraGeckoCookieBridge.clearPrivateCookies()
        assertNull(VelunaraGeckoCookieBridge.getCookies("https://secure.example.com/data", isPrivate = true))
    }

    @Test
    fun testHeaderRegistry_PutAndRetrieveByUrlAndId() {
        val testUrl = "https://cdn.example.org/archive.tar.gz"
        val testHeaders = mapOf(
            "Referer" to "https://example.org/downloads",
            "Authorization" to "Bearer xyz-secret"
        )
        val downloadId = "velunara-dl-uuid-1001"

        VelunaraDownloadHeaderRegistry.put(
            url = testUrl,
            headers = testHeaders,
            downloadId = downloadId,
            isPrivate = false
        )

        // Lookup by URL
        val fromUrl = VelunaraDownloadHeaderRegistry.headersFor(url = testUrl, isPrivate = false)
        assertEquals(2, fromUrl.size)
        assertEquals("Bearer xyz-secret", fromUrl["Authorization"])

        // Lookup by downloadId
        val fromId = VelunaraDownloadHeaderRegistry.headersFor(url = "", downloadId = downloadId, isPrivate = false)
        assertEquals("https://example.org/downloads", fromId["Referer"])
    }

    @Test
    fun testHeaderRegistry_PrivateIsolation() {
        val testUrl = "https://private-cdn.org/confidential.pdf"
        val secretHeaders = mapOf(
            "Authorization" to "Bearer super-private-token"
        )
        val dlId = "private-dl-001"

        VelunaraDownloadHeaderRegistry.put(
            url = testUrl,
            headers = secretHeaders,
            downloadId = dlId,
            isPrivate = true
        )

        // Private lookup should find it
        val privateHeaders = VelunaraDownloadHeaderRegistry.headersFor(url = testUrl, downloadId = dlId, isPrivate = true)
        assertEquals("Bearer super-private-token", privateHeaders["Authorization"])

        // Standard lookup MUST NOT find private headers
        val standardHeaders = VelunaraDownloadHeaderRegistry.headersFor(url = testUrl, downloadId = dlId, isPrivate = false)
        assertTrue(standardHeaders.isEmpty())

        // Clearing private headers removes them
        VelunaraDownloadHeaderRegistry.clearPrivateHeaders()
        val afterClear = VelunaraDownloadHeaderRegistry.headersFor(url = testUrl, downloadId = dlId, isPrivate = true)
        assertTrue(afterClear.isEmpty())
    }
}
