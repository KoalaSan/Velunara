package com.velunara.browser.engine

import com.velunara.browser.browser.VelunaraTabSurface
import com.velunara.browser.browser.PlaceholderTabController
import org.junit.Assert.*
import org.junit.Test

/**
 * Stage 3 Verification Suite:
 * Validates the tab/engine consolidation:
 * - Unified VelunaraTabSurface contract
 * - Placeholder background tab isolation without active session allocation
 * - State and url metadata retrieval
 */
class Stage3TabEngineConsolidationTest {

    @Test
    fun testPlaceholderTabSurface_lightweightContract() {
        val placeholder = PlaceholderTabController(
            org.mockito.kotlin.mock(),
            "Example Domain",
            "https://example.com",
            null,
            "tab_12345",
            "group_1",
            "Main Group",
            false
        )

        assertTrue(placeholder is VelunaraTabSurface)
        assertEquals("Example Domain", placeholder.title)
        assertEquals("https://example.com", placeholder.url)
        assertEquals("tab_12345", placeholder.tabId)
        assertEquals("group_1", placeholder.getTabGroupId())
        assertEquals("Main Group", placeholder.getTabGroupTitle())
        assertFalse(placeholder.isIncognito)
        assertNotNull(placeholder.tabView)
    }

    @Test
    fun testPrivateTabPlaceholder_incognitoFlagPreserved() {
        val privatePlaceholder = PlaceholderTabController(
            org.mockito.kotlin.mock(),
            "Private Window",
            "https://secure.example.com",
            null,
            "private_tab_999",
            null,
            null,
            true
        )

        assertTrue(privatePlaceholder is VelunaraTabSurface)
        assertTrue(privatePlaceholder.isIncognito)
        assertEquals("private_tab_999", privatePlaceholder.tabId)
    }
}
