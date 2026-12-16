package com.velunara.browser.engine

import com.velunara.browser.engine.gecko.VelunaraMaintenancePolicy
import org.junit.Assert.*
import org.junit.Test

class VelunaraMaintenancePolicyTest {
    @Test fun databaseCompactionIsNotRepeatedOnEveryAppBackground() {
        val last = 1_000_000L
        assertFalse(VelunaraMaintenancePolicy.isDue(last, last + 60_000L, VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS))
        assertFalse(VelunaraMaintenancePolicy.isDue(last, last + VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS - 1L, VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS))
        assertTrue(VelunaraMaintenancePolicy.isDue(last, last + VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS, VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS))
    }

    @Test fun firstMaintenanceAndClockRollbackRemainRecoverable() {
        assertTrue(VelunaraMaintenancePolicy.isDue(0L, 10_000L, VelunaraMaintenancePolicy.SWEEP_INTERVAL_MS))
        assertTrue(VelunaraMaintenancePolicy.isDue(20_000L, 10_000L, VelunaraMaintenancePolicy.SWEEP_INTERVAL_MS))
        assertFalse(VelunaraMaintenancePolicy.isDue(20_000L, 20_000L, VelunaraMaintenancePolicy.SWEEP_INTERVAL_MS))
    }
}
