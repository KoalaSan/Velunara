package com.velunara.browser.unit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VelunaraDnsCatalogTest {
    @Test fun catalogIsValid() {
        assertTrue(VelunaraDnsCatalog.validateCatalog().toString(), VelunaraDnsCatalog.validateCatalog().isEmpty())
    }

    @Test fun legacyModesStillResolve() {
        listOf("CLOUDFLARE", "GOOGLE", "CLEANBROWSING", "OPENDNS", "NEXTDNS", "QUAD9").forEach {
            assertNotNull(it, VelunaraDnsCatalog.find(it))
        }
        assertEquals("https://cloudflare-dns.com/dns-query", VelunaraDnsCatalog.find("CLOUDFLARE")?.dohUrl)
    }

    @Test fun nextDnsProfileUrl() {
        assertEquals("https://dns.nextdns.io/abc123", VelunaraDnsCatalog.nextDnsUrl(" abc123 "))
        assertEquals("https://dns.nextdns.io/dns-query", VelunaraDnsCatalog.nextDnsUrl(""))
        assertEquals("https://dns.nextdns.io/dns-query", VelunaraDnsCatalog.nextDnsUrl("../evil"))
        assertFalse(VelunaraDnsCatalog.isValidNextDnsProfileId("ab"))
    }
}
