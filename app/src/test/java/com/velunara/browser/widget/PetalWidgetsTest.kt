package com.velunara.browser.widget

import android.graphics.Color
import com.velunara.browser.widget.glance.VELUNARA_RADIUS_FULL
import com.velunara.browser.widget.glance.VelunaraWidgetAction
import com.velunara.browser.widget.glance.VelunaraWidgetConfig
import com.velunara.browser.widget.glance.VelunaraWidgetKind
import com.velunara.browser.widget.glance.VelunaraWidgetShape
import com.velunara.browser.widget.glance.planLayout
import com.velunara.browser.widget.liquidglass.VelunaraBlurConfig
import com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for Velunara home-screen widgets:
 * - Glance layout sizing, priority slot dropping, and shape/action consistency
 * - Custom color sync & fallback action mappings
 * - Liquid Glass config normalization, tint/edge calculations, ink contrast, and fallback bounds
 */
class VelunaraWidgetsTest {

    @Test
    fun lensActionUsesCanonicalActionConstant() {
        assertEquals(
            VelunaraSearchWidgetProvider.ACTION_OPEN_LENS,
            VelunaraWidgetAction.LENS.intentAction
        )
        assertFalse(VelunaraWidgetAction.pickable.contains(VelunaraWidgetAction.SEARCH))
        assertTrue(VelunaraWidgetAction.pickable.contains(VelunaraWidgetAction.NONE))
    }

    @Test
    fun widgetConfigDefaultsAndSyncColors() {
        val velunara1 = VelunaraWidgetConfig.defaults(VelunaraWidgetKind.VELUNARA1)
        assertEquals(3, velunara1.barActions.size)
        assertEquals(4, velunara1.tiles.size)
        assertTrue(velunara1.showBadge)

        val velunara2 = VelunaraWidgetConfig.defaults(VelunaraWidgetKind.VELUNARA2)
        assertFalse(velunara2.showBadge)
        assertEquals(0, velunara2.tiles.size)

        val customColor = Color.MAGENTA
        val synced = velunara1.copy(syncColors = true, syncColor = customColor)
        assertEquals(customColor, synced.barColor(0))
        assertEquals(customColor, synced.tileColor(2))

        val perSlot = velunara1.copy(
            syncColors = false,
            barColors = listOf(Color.RED, 0, Color.BLUE, 0)
        )
        assertEquals(Color.RED, perSlot.barColor(0))
        assertEquals(0, perSlot.barColor(1))
    }

    @Test
    fun layoutPlannerHandlesCompactExpandedAndNarrowSizes() {
        val cfg = VelunaraWidgetConfig.defaults(VelunaraWidgetKind.VELUNARA1).copy(cornerRadius = 24)

        val compact = planLayout(cfg, widthDp = 320f, heightDp = 56f)
        assertFalse(compact.expanded)
        assertTrue(compact.tiles.isEmpty())
        assertTrue(compact.showBadge)
        assertTrue(compact.hintWidthDp >= 48)
        assertEquals(24, compact.radius)

        val expanded = planLayout(cfg, widthDp = 340f, heightDp = 140f)
        assertTrue(expanded.expanded)
        assertEquals(4, expanded.tiles.size)
        assertTrue(expanded.showTileLabels)
        assertEquals(16, expanded.fieldRadius)

        val narrow = planLayout(cfg, widthDp = 110f, heightDp = 52f)
        assertTrue(narrow.hintWidthDp >= 48)
        assertTrue(narrow.buttons.size < cfg.barActions.size)
    }

    @Test
    fun shapeLookupFallsBackCleanly() {
        assertEquals(VelunaraWidgetShape.COOKIE_12, VelunaraWidgetShape.fromId("cookie12", VelunaraWidgetShape.CIRCLE))
        assertEquals(VelunaraWidgetShape.CIRCLE, VelunaraWidgetShape.fromId("unknown_shape", VelunaraWidgetShape.CIRCLE))
    }

    @Test
    fun liquidGlassConfigNormalizeAndColors() {
        assertTrue(VelunaraBlurConfig.DEFAULT_EDGE_ALPHA in 0..100)

        val normalized = VelunaraBlurConfig.normalize(
            VelunaraBlurConfig(
                blurRadius = 99f,
                refractionHeight = -5f,
                refractionOffset = 400f,
                cornerRadius = 200f,
                edgeAlpha = 180,
                darkLightMode = 9,
                darkLightIntensity = -10,
                tintAlpha = 999
            )
        )
        assertEquals(50f, normalized.blurRadius, 0.001f)
        assertEquals(1f, normalized.refractionHeight, 0.001f)
        assertEquals(150f, normalized.refractionOffset, 0.001f)
        assertEquals(60f, normalized.cornerRadius, 0.001f)
        assertEquals(100, normalized.edgeAlpha)
        assertEquals(VelunaraBlurConfig.DARK_LIGHT_LIGHT, normalized.darkLightMode)
        assertEquals(0, normalized.darkLightIntensity)
        assertEquals(255, normalized.tintAlpha)

        val dark = VelunaraBlurConfig(darkLightMode = VelunaraBlurConfig.DARK_LIGHT_DARK, darkLightIntensity = 50)
        val darkColor = dark.getDarkLightColor()
        assertEquals(0, darkColor and 0x00FFFFFF)
        assertTrue((darkColor ushr 24) in 126..128)

        val off = VelunaraBlurConfig(darkLightMode = VelunaraBlurConfig.DARK_LIGHT_OFF, darkLightIntensity = 50)
        assertEquals(0, off.getDarkLightColor())
    }

    @Test
    fun liquidGlassInkContrastAndFallbackRect() {
        val auto = VelunaraBlurConfig(darkLightMode = VelunaraBlurConfig.DARK_LIGHT_OFF)
        assertEquals(0xFFFFFFFF.toInt(), VelunaraWallpaperBlurHelper.inkFor(auto, 0.20f))
        assertEquals(0xE6101418.toInt(), VelunaraWallpaperBlurHelper.inkFor(auto, 0.85f))

        val forcedLight = VelunaraBlurConfig(darkLightMode = VelunaraBlurConfig.DARK_LIGHT_LIGHT)
        assertEquals(0xE6101418.toInt(), VelunaraWallpaperBlurHelper.inkFor(forcedLight, 0.1f))

        val forcedDark = VelunaraBlurConfig(darkLightMode = VelunaraBlurConfig.DARK_LIGHT_DARK)
        assertEquals(0xFFFFFFFF.toInt(), VelunaraWallpaperBlurHelper.inkFor(forcedDark, 0.9f))

        val rect = VelunaraWallpaperBlurHelper.computeFallbackRect(
            screenW = 1080,
            screenH = 2400,
            density = 3f,
            minWidthDp = 280,
            minHeightDp = 56,
            isPill = false
        )
        assertNotNull(rect)
        assertTrue(rect!!.left >= 0 && rect.top >= 0)
        assertTrue(rect.right <= 1080 && rect.bottom <= 2400)
        assertEquals(840, VelunaraWallpaperBlurHelper.computeFallbackSize(1080, 2400, 3f, 280, 56, false).first)
        assertEquals(168, VelunaraWallpaperBlurHelper.computeFallbackSize(1080, 2400, 3f, 280, 56, false).second)

        assertNull(VelunaraWallpaperBlurHelper.computeFallbackRect(0, 2400, 3f, 200, 48, true))
    }
}
