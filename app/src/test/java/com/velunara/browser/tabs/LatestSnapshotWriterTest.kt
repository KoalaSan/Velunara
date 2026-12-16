package com.velunara.browser.tabs

import com.velunara.browser.browser.LatestSnapshotWriter
import org.junit.Assert.*
import org.junit.Test

class LatestSnapshotWriterTest {
    @Test fun rapidChangesQueueOneWorkerAndPersistOnlyTheLatestPendingSnapshot() {
        val tasks = ArrayDeque<() -> Unit>()
        val written = mutableListOf<Int>()
        val writer = LatestSnapshotWriter<Int>(tasks::addLast, written::add) { throw it }
        repeat(1000) { writer.submit(it) }
        assertEquals(1, tasks.size)
        tasks.removeFirst().invoke()
        assertEquals(listOf(999), written)
        assertTrue(tasks.isEmpty())
    }

    @Test fun changesArrivingDuringAWriteAreNotLost() {
        val tasks = ArrayDeque<() -> Unit>()
        val written = mutableListOf<Int>()
        lateinit var writer: LatestSnapshotWriter<Int>
        writer = LatestSnapshotWriter(tasks::addLast, { value ->
            written.add(value)
            if (value == 1) {
                writer.submit(2)
                writer.submit(3)
            }
        }, { throw it })
        writer.submit(1)
        tasks.removeFirst().invoke()
        assertEquals(listOf(1, 3), written)
        assertTrue(tasks.isEmpty())
    }

    @Test fun aFailedWriteDoesNotBlockLaterChanges() {
        val tasks = ArrayDeque<() -> Unit>()
        val written = mutableListOf<Int>()
        val errors = mutableListOf<Exception>()
        val writer = LatestSnapshotWriter<Int>(tasks::addLast, {
            if (it == 1) error("Disk failure") else written.add(it)
        }, errors::add)
        writer.submit(1)
        tasks.removeFirst().invoke()
        writer.submit(2)
        tasks.removeFirst().invoke()
        assertEquals(1, errors.size)
        assertEquals(listOf(2), written)
    }

    @Test fun aNewWriteIsScheduledAfterThePreviousWorkerFinishes() {
        val tasks = ArrayDeque<() -> Unit>()
        val written = mutableListOf<List<String>>()
        val writer = LatestSnapshotWriter<List<String>>(tasks::addLast, written::add) { throw it }
        writer.submit(listOf("pinned"))
        tasks.removeFirst().invoke()
        writer.submit(emptyList())
        assertEquals(1, tasks.size)
        tasks.removeFirst().invoke()
        assertEquals(listOf(listOf("pinned"), emptyList<String>()), written)
    }
}
