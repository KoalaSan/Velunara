package com.velunara.browser.ui.blur

import com.velunara.browser.ui.glass.RefractionTuning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for live blur & Liquid Glass configuration/math:
 * - Behind-window blur method resolution (Auto / System / In-app)
 * - Radius & dim bounds clamping
 * - Refraction tuning enablement thresholds
 */
class VelunaraLiveBlurTest {

    @Test
    fun resolveBlurMethodHandlesOsAvailability() {
        assertEquals(VelunaraBlurMode.SYSTEM, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.AUTO, osAvailable = true))
        assertEquals(VelunaraBlurMode.IN_APP, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.AUTO, osAvailable = false))

        assertEquals(VelunaraBlurMode.SYSTEM, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.SYSTEM, osAvailable = true))
        assertEquals(VelunaraBlurMode.NONE, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.SYSTEM, osAvailable = false))

        assertEquals(VelunaraBlurMode.IN_APP, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.IN_APP, osAvailable = true))
        assertEquals(VelunaraBlurMode.IN_APP, VelunaraBlurPrefs.resolveMode(VelunaraBlurMethod.IN_APP, osAvailable = false))
    }

    @Test
    fun radiusPxClampsSafelyForHighDensity() {
        assertEquals(0, VelunaraBlurPrefs.radiusPx(-4f, 3f))
        assertEquals(72, VelunaraBlurPrefs.radiusPx(24f, 3f))
        // Even max strength (60dp) at 4x density must respect MAX_RADIUS_PX (200px)
        assertEquals(200, VelunaraBlurPrefs.radiusPx(VelunaraBlurPrefs.MAX_STRENGTH_DP, 4f))
    }

    @Test
    fun blurMethodParsingFallsBackToAuto() {
        assertEquals(VelunaraBlurMethod.AUTO, VelunaraBlurMethod.fromId(null))
        assertEquals(VelunaraBlurMethod.AUTO, VelunaraBlurMethod.fromId("unknown"))
        assertEquals(VelunaraBlurMethod.SYSTEM, VelunaraBlurMethod.fromId("system"))
        assertEquals(VelunaraBlurMethod.IN_APP, VelunaraBlurMethod.fromId("inapp"))
    }

    @Test
    fun refractionTuningEnabledThresholds() {
        assertTrue(RefractionTuning(1f, 1f).enabled)
        assertFalse(RefractionTuning(0f, 1f).enabled)
        assertFalse(RefractionTuning(1f, 0f).enabled)
        assertFalse(RefractionTuning(0.0005f, 1f).enabled)
    }

    @Test
    fun blurStateActiveDependsOnBothEnabledAndMode() {
        assertTrue(VelunaraBlurState(enabled = true, mode = VelunaraBlurMode.IN_APP, strengthDp = 24f, dim = 0.12f).active)
        assertFalse(VelunaraBlurState(enabled = false, mode = VelunaraBlurMode.IN_APP, strengthDp = 24f, dim = 0.12f).active)
        assertFalse(VelunaraBlurState(enabled = true, mode = VelunaraBlurMode.NONE, strengthDp = 24f, dim = 0.12f).active)
    }
}
