package com.velunara.browser.unit

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class VelunaraHomepageTest {

    @Test
    fun isHomePageIdentifiesBuiltInHomePages() {
        assertTrue(VelunaraBrowserUtils.isHomePage(null))
        assertTrue(VelunaraBrowserUtils.isHomePage(""))
        assertTrue(VelunaraBrowserUtils.isHomePage("   "))
        assertTrue(VelunaraBrowserUtils.isHomePage("about:blank"))
        assertTrue(VelunaraBrowserUtils.isHomePage("about:home"))
        assertTrue(VelunaraBrowserUtils.isHomePage("velunara://home"))
        assertTrue(VelunaraBrowserUtils.isHomePage("velunara://start"))
        assertFalse(VelunaraBrowserUtils.isHomePage("https://google.com"))
        assertFalse(VelunaraBrowserUtils.isHomePage("https://duckduckgo.com"))
    }

    @Test
    fun defaultHomepageReturnsAboutHome() {
        val sp = mock(SharedPreferences::class.java)
        `when`(sp.getString("sp_home_type", "0")).thenReturn("0")
        val effective = VelunaraBrowserUtils.getEffectiveHomepageUrl(context = null, sp = sp)
        assertEquals("about:home", effective)
    }

    @Test
    fun customHomepageReturnsCustomUrl() {
        val sp = mock(SharedPreferences::class.java)
        `when`(sp.getString("sp_home_type", "0")).thenReturn("1")
        `when`(sp.getString("sp_custom_homepage_url", "https://google.com")).thenReturn("https://duckduckgo.com")
        val effective = VelunaraBrowserUtils.getEffectiveHomepageUrl(context = null, sp = sp)
        assertEquals("https://duckduckgo.com", effective)
    }

    @Test
    fun customHomepageAddsHttpsPrefixWhenMissing() {
        val sp = mock(SharedPreferences::class.java)
        `when`(sp.getString("sp_home_type", "0")).thenReturn("1")
        `when`(sp.getString("sp_custom_homepage_url", "https://google.com")).thenReturn("duckduckgo.com")
        val effective = VelunaraBrowserUtils.getEffectiveHomepageUrl(context = null, sp = sp)
        assertEquals("https://duckduckgo.com", effective)
    }

    @Test
    fun blankCustomHomepageFallsBackToAboutHome() {
        val sp = mock(SharedPreferences::class.java)
        `when`(sp.getString("sp_home_type", "0")).thenReturn("1")
        `when`(sp.getString("sp_custom_homepage_url", "https://google.com")).thenReturn("   ")
        val effective = VelunaraBrowserUtils.getEffectiveHomepageUrl(context = null, sp = sp)
        assertEquals("about:home", effective)
    }
}
