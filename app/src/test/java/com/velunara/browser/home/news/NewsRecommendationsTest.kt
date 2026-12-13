package com.velunara.browser.home.news

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class NewsRecommendationsTest {
    private val sources = listOf(
        NewsSource("English in Canada", "https://example.com/1", "CA", "en"),
        NewsSource("Spanish in Mexico", "https://example.com/2", "MX", "es"),
        NewsSource("Spanish in Spain", "https://example.com/3", "ES", "es"),
        NewsSource("French abroad", "https://example.com/4", "FR", "fr"),
        NewsSource("French in Canada", "https://example.com/5", "CA", "fr")
    )

    @Test
    fun spanishPrioritizesSpainEvenWhenTheDeviceRegionDiffers() {
        assertEquals(listOf(sources[2], sources[1]),
            VelunaraNewsManager.recommended(sources, Locale.forLanguageTag("es-MX")).take(2))
    }

    @Test
    fun frenchPrioritizesTheDeviceRegionAndThenTheDeviceLanguage() {
        assertEquals(listOf(sources[4], sources[3], sources[0]),
            VelunaraNewsManager.recommended(sources, Locale.CANADA_FRENCH).take(3))
    }
}
