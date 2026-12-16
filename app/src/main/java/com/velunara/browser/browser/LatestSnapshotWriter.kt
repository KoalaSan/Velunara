package com.velunara.browser.browser

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Bounded queue for replace-all snapshots: only the newest pending state needs writing. */
internal class LatestSnapshotWriter<T : Any>(
    private val execute: (() -> Unit) -> Unit,
    private val write: (T) -> Unit,
    private val onFailure: (Exception) -> Unit
) {
    private val latest = AtomicReference<T?>(null)
    private val scheduled = AtomicBoolean(false)

    fun submit(snapshot: T) {
        latest.set(snapshot)
        schedule()
    }

    private fun schedule() {
        if (!scheduled.compareAndSet(false, true)) return
        try {
            execute {
                try {
                    while (true) {
                        val snapshot = latest.getAndSet(null) ?: break
                        try { write(snapshot) } catch (e: Exception) { onFailure(e) }
                    }
                } finally {
                    scheduled.set(false)
                    // Cover a submit racing between the final read and releasing the worker.
                    if (latest.get() != null) schedule()
                }
            }
        } catch (e: Exception) {
            scheduled.set(false)
            onFailure(e)
        }
    }
}
