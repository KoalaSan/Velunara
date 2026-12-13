package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.layout.VelunaraLayoutSettings
import com.velunara.browser.ui.theme.layout.VelunaraPullRefreshStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class VelunaraPullRefreshStyleTest {

    @Test
    fun testFromKeyValid() {
        assertEquals(VelunaraPullRefreshStyle.CURRENT, VelunaraPullRefreshStyle.fromKey("CURRENT"))
        assertEquals(VelunaraPullRefreshStyle.CURRENT, VelunaraPullRefreshStyle.fromKey("current"))
        assertEquals(VelunaraPullRefreshStyle.OVERCAST_MORPH, VelunaraPullRefreshStyle.fromKey("OVERCAST_MORPH"))
        assertEquals(VelunaraPullRefreshStyle.FIREFOX, VelunaraPullRefreshStyle.fromKey("firefox"))
        assertEquals(VelunaraPullRefreshStyle.WAVY_ARC, VelunaraPullRefreshStyle.fromKey("WAVY_ARC"))
        assertEquals(VelunaraPullRefreshStyle.MORPH_LADDER, VelunaraPullRefreshStyle.fromKey("morph_ladder"))
        assertEquals(VelunaraPullRefreshStyle.LIQUID_BRIDGE, VelunaraPullRefreshStyle.fromKey("LIQUID_BRIDGE"))
    }

    @Test
    fun testFromKeyFallback() {
        assertEquals(VelunaraPullRefreshStyle.CURRENT, VelunaraPullRefreshStyle.fromKey(null))
        assertEquals(VelunaraPullRefreshStyle.CURRENT, VelunaraPullRefreshStyle.fromKey(""))
        assertEquals(VelunaraPullRefreshStyle.CURRENT, VelunaraPullRefreshStyle.fromKey("NON_EXISTENT_STYLE"))
    }

    @Test
    fun testAllStylesHaveTitlesAndSubtitles() {
        for (style in VelunaraPullRefreshStyle.entries) {
            org.junit.Assert.assertTrue(style.title.isNotBlank())
            org.junit.Assert.assertTrue(style.subtitle.isNotBlank())
            org.junit.Assert.assertTrue(style.key.isNotBlank())
        }
    }

    @Test
    fun testPreferenceKeyMatchesSpec() {
        assertEquals("sp_pull_refresh_style", VelunaraLayoutSettings.KEY_PULL_REFRESH_STYLE)
    }
}
