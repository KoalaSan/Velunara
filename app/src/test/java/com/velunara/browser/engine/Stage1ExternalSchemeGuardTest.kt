package com.velunara.browser.engine

import com.velunara.browser.engine.gecko.VelunaraEngineBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stage 1 Verification Suite – External Scheme Guard
 *
 * Directly tests [VelunaraEngineBridge.INTERNAL_SCHEMES], [VelunaraEngineBridge.isInternalScheme],
 * and [VelunaraEngineBridge.isExternalScheme] against all 15 internal schemes, external schemes,
 * casing variations, and edge cases (null, empty, whitespace).
 *
 * Ensures web navigations (http, https, about, velunara, data, blob, file, javascript, view-source,
 * resource, moz-extension, content, ws, wss, ftp) remain inside Velunara Browser and never fire
 * an external ACTION_VIEW intent to another browser.
 */
class Stage1ExternalSchemeGuardTest {

    // ---------------------------------------------------------------------------
    // Internal Schemes List Verification (Contract Parity)
    // ---------------------------------------------------------------------------

    @Test
    fun internalSchemes_containsExactly15RequiredSchemes() {
        val expectedSchemes = listOf(
            "http:", "https:", "about:", "velunara:", "data:", "blob:", "file:",
            "javascript:", "view-source:", "resource:", "moz-extension:",
            "content:", "ws:", "wss:", "ftp:"
        )
        assertEquals(15, VelunaraEngineBridge.INTERNAL_SCHEMES.size)
        assertEquals(expectedSchemes, VelunaraEngineBridge.INTERNAL_SCHEMES)
    }

    @Test
    fun internalSchemes_doesNotContainExternalSchemes() {
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("mailto:"))
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("tel:"))
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("market:"))
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("intent:"))
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("sms:"))
        assertFalse(VelunaraEngineBridge.INTERNAL_SCHEMES.contains("geo:"))
    }

    // ---------------------------------------------------------------------------
    // All 15 Internal / Web Schemes — Must return true for isInternalScheme
    // and false for isExternalScheme (Browser handles these internally)
    // ---------------------------------------------------------------------------

    @Test
    fun http_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("http://example.com"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("http://example.com"))
    }

    @Test
    fun https_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("https://example.com/path?q=1"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("https://example.com/path?q=1"))
    }

    @Test
    fun about_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("about:blank"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("about:blank"))
    }

    @Test
    fun about_home_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("about:home"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("about:home"))
    }

    @Test
    fun velunara_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("velunara://newtab"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("velunara://newtab"))
    }

    @Test
    fun data_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("data:text/html,<h1>Hi</h1>"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("data:text/html,<h1>Hi</h1>"))
    }

    @Test
    fun blob_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("blob:https://example.com/uuid-1234"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("blob:https://example.com/uuid-1234"))
    }

    @Test
    fun file_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("file:///sdcard/index.html"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("file:///sdcard/index.html"))
    }

    @Test
    fun javascript_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("javascript:void(0)"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("javascript:void(0)"))
    }

    @Test
    fun view_source_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("view-source:https://example.com"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("view-source:https://example.com"))
    }

    @Test
    fun resource_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("resource://gre/res/EditorOverride.css"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("resource://gre/res/EditorOverride.css"))
    }

    @Test
    fun moz_extension_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("moz-extension://abc123/background.html"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("moz-extension://abc123/background.html"))
    }

    @Test
    fun content_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("content://com.android.contacts/contacts"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("content://com.android.contacts/contacts"))
    }

    @Test
    fun ws_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("ws://localhost:8080/socket"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("ws://localhost:8080/socket"))
    }

    @Test
    fun wss_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("wss://echo.websocket.org"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("wss://echo.websocket.org"))
    }

    @Test
    fun ftp_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("ftp://ftp.example.com/file.txt"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("ftp://ftp.example.com/file.txt"))
    }

    // ---------------------------------------------------------------------------
    // Case Insensitivity — Upper, lower, and mixed case
    // ---------------------------------------------------------------------------

    @Test
    fun http_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("HTTP://EXAMPLE.COM"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("HTTP://EXAMPLE.COM"))
    }

    @Test
    fun https_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("Https://secure.example.com"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("Https://secure.example.com"))
    }

    @Test
    fun about_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("ABOUT:blank"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("ABOUT:blank"))
        assertTrue(VelunaraEngineBridge.isInternalScheme("About:Home"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("About:Home"))
    }

    @Test
    fun velunara_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("VELUNARA://BOOKMARKS"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("VELUNARA://BOOKMARKS"))
    }

    @Test
    fun data_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("DATA:text/plain;charset=utf-8,Hello"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("DATA:text/plain;charset=utf-8,Hello"))
    }

    @Test
    fun blob_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("BLOB:https://example.com/xyz"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("BLOB:https://example.com/xyz"))
    }

    @Test
    fun file_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("File:///sdcard/document.pdf"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("File:///sdcard/document.pdf"))
    }

    @Test
    fun javascript_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("JavaScript:window.close()"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("JavaScript:window.close()"))
    }

    @Test
    fun view_source_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("VIEW-SOURCE:https://example.com"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("VIEW-SOURCE:https://example.com"))
    }

    @Test
    fun resource_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("RESOURCE://gre/res/test.css"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("RESOURCE://gre/res/test.css"))
    }

    @Test
    fun moz_extension_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("Moz-Extension://uuid/popup.html"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("Moz-Extension://uuid/popup.html"))
    }

    @Test
    fun content_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("CONTENT://media/external/images"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("CONTENT://media/external/images"))
    }

    @Test
    fun ws_wss_mixedCase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("Ws://echo.websocket.events"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("Ws://echo.websocket.events"))
        assertTrue(VelunaraEngineBridge.isInternalScheme("WSS://secure.websocket.events"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("WSS://secure.websocket.events"))
    }

    @Test
    fun ftp_uppercase_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("FTP://FTP.EXAMPLE.COM/PUB"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("FTP://FTP.EXAMPLE.COM/PUB"))
    }

    // ---------------------------------------------------------------------------
    // Null, Empty String, and Whitespace Handling
    // ---------------------------------------------------------------------------

    @Test
    fun null_url_isNeitherInternalNorExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme(null))
        assertFalse(VelunaraEngineBridge.isExternalScheme(null))
    }

    @Test
    fun emptyString_url_isNeitherInternalNorExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme(""))
        assertFalse(VelunaraEngineBridge.isExternalScheme(""))
    }

    @Test
    fun whitespaceOnly_url_isNeitherInternalNorExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("   "))
        assertFalse(VelunaraEngineBridge.isExternalScheme("   "))
        assertFalse(VelunaraEngineBridge.isInternalScheme("\t\n\r  "))
        assertFalse(VelunaraEngineBridge.isExternalScheme("\t\n\r  "))
    }

    @Test
    fun paddedWhitespace_internalUrl_isInternal() {
        assertTrue(VelunaraEngineBridge.isInternalScheme("   https://example.com   "))
        assertFalse(VelunaraEngineBridge.isExternalScheme("   https://example.com   "))
        assertTrue(VelunaraEngineBridge.isInternalScheme("\t http://localhost:3000\n"))
        assertFalse(VelunaraEngineBridge.isExternalScheme("\t http://localhost:3000\n"))
    }

    @Test
    fun paddedWhitespace_externalUrl_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("   mailto:test@example.com   "))
        assertTrue(VelunaraEngineBridge.isExternalScheme("   mailto:test@example.com   "))
        assertFalse(VelunaraEngineBridge.isInternalScheme("\t tel:+1234567890 \n"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("\t tel:+1234567890 \n"))
    }

    // ---------------------------------------------------------------------------
    // External Schemes — Must return false for isInternalScheme and true for isExternalScheme
    // (Android dispatches these to external applications)
    // ---------------------------------------------------------------------------

    @Test
    fun mailto_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("mailto:user@example.com"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("mailto:user@example.com"))
    }

    @Test
    fun tel_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("tel:+15551234567"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("tel:+15551234567"))
    }

    @Test
    fun market_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("market://details?id=com.example.app"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("market://details?id=com.example.app"))
    }

    @Test
    fun intent_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("intent://scan/#Intent;scheme=zxing;end"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("intent://scan/#Intent;scheme=zxing;end"))
    }

    @Test
    fun sms_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("sms:+15551234567"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("sms:+15551234567"))
    }

    @Test
    fun geo_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("geo:37.786971,-122.399677"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("geo:37.786971,-122.399677"))
    }

    @Test
    fun facetime_isExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("facetime:user@example.com"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("facetime:user@example.com"))
    }

    @Test
    fun thirdPartyApps_areExternal() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("whatsapp://send?text=Hello"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("whatsapp://send?text=Hello"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("tg://resolve?domain=velunara"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("tg://resolve?domain=velunara"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("alipays://platformapi/startapp"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("alipays://platformapi/startapp"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("weixin://dl/chat"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("weixin://dl/chat"))
    }

    @Test
    fun externalSchemes_caseInsensitivity() {
        assertFalse(VelunaraEngineBridge.isInternalScheme("MAILTO:user@example.com"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("MAILTO:user@example.com"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("Tel:+15551234567"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("Tel:+15551234567"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("INTENT://scan/#Intent;scheme=zxing;end"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("INTENT://scan/#Intent;scheme=zxing;end"))

        assertFalse(VelunaraEngineBridge.isInternalScheme("Market://details?id=com.example.app"))
        assertTrue(VelunaraEngineBridge.isExternalScheme("Market://details?id=com.example.app"))
    }
}
