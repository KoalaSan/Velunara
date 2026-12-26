package com.velunara.browser.adblock

import com.velunara.browser.browser.VelunaraFilterSubscriptionManager
import org.junit.Assert.*
import org.junit.Test

class VelunaraFilterSubscriptionManagerTest {

    @Test
    fun cosmeticAndScriptletRulesStartingWithHashAreKept() {
        for (rule in listOf("##.ad-banner", "#@#.ad", "#?#div:has(.ad)", "#\$#abort-on-property-read x", "#%#//scriptlet('x')")) {
            assertTrue("$rule must reach the engine", VelunaraFilterSubscriptionManager.shouldKeepListLine(rule))
        }
    }

    @Test
    fun commentsAndBlankLinesAreDropped() {
        for (line in listOf("", "! comment", "# hosts comment", "####", "#")) {
            assertFalse("'$line' must be dropped", VelunaraFilterSubscriptionManager.shouldKeepListLine(line))
        }
        assertTrue(VelunaraFilterSubscriptionManager.shouldKeepListLine("||ads.example.com^"))
        assertTrue(VelunaraFilterSubscriptionManager.shouldKeepListLine("@@||ok.example.com^"))
    }

    @Test
    fun includeDirectiveIsParsed() {
        assertEquals("filters-2026.txt", VelunaraFilterSubscriptionManager.parseIncludeTarget("!#include filters-2026.txt"))
        assertNull(VelunaraFilterSubscriptionManager.parseIncludeTarget("!#include"))
        assertNull(VelunaraFilterSubscriptionManager.parseIncludeTarget("! normal comment"))
    }

    @Test
    fun hostsFilesAreDetected() {
        val hosts = (1..10).joinToString("\n") { "0.0.0.0 ads$it.example.net" }
        assertTrue(VelunaraFilterSubscriptionManager.looksLikeHostsFile("# header\n$hosts"))
        val abp = (1..10).joinToString("\n") { "||ads$it.example.net^" }
        assertFalse(VelunaraFilterSubscriptionManager.looksLikeHostsFile(abp))
    }

    @Test
    fun thirdPartyOnlyListsAreNotFirstPartyProtected() {
        assertFalse(VelunaraFilterSubscriptionManager.isFirstPartyProtected("ubo_cookies"))
        assertFalse(VelunaraFilterSubscriptionManager.isFirstPartyProtected("fanboy_mobile_promo"))
        assertTrue(VelunaraFilterSubscriptionManager.isFirstPartyProtected("easylist"))
    }
}
