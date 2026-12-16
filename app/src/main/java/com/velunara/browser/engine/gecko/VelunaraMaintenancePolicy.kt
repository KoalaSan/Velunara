package com.velunara.browser.engine.gecko

/** Limits disk maintenance without relying on process lifetime. */
internal object VelunaraMaintenancePolicy {
    const val SWEEP_INTERVAL_MS = 24 * 60 * 60 * 1000L
    const val DATABASE_INTERVAL_MS = 7 * SWEEP_INTERVAL_MS

    fun isDue(lastSuccess: Long, now: Long, intervalMs: Long): Boolean =
        lastSuccess <= 0L || now < lastSuccess || now - lastSuccess >= intervalMs
}
