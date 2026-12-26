package com.velunara.browser.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VelunaraAnimatedWallpaperCatalogTest {
    @Test
    fun eachRequestedStyleHasFiveDistinctAnimatedWallpapers() {
        for (category in listOf("E-girl", "Gothic", "Anime")) {
            val entries = PRESET_WALLPAPERS.filter {
                it.category == category && it.fullUrl.startsWith("velunara:animated:")
            }
            assertEquals(category, 5, entries.size)
            assertEquals(category, 5, entries.map { it.fullUrl }.distinct().size)
            assertTrue(entries.all { it.titleRes != 0 })
        }
    }
}
