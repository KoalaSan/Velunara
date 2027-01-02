package com.velunara.browser.logger

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CrashHistoryTest {
    @get:Rule val folder = TemporaryFolder()

    private fun time(value: Long) = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(value))
    private fun historical(value: Long, reason: String = "NATIVE_CRASH") =
        "=== VELUNARA CRASH SUMMARY ===\nType: Historical exit\nTimestamp: ${time(value)}\nExit reason: $reason\nExit status: 11"

    @Test fun historicalReportExcludesRawDescriptionDeviceAndTombstone() {
        val raw = """
            === VELUNARA BROWSER HISTORICAL NATIVE / PROCESS CRASH ===
            Timestamp: 2026-01-01 01:02:03.004
            Process Name: example.test.browser (PID 12345)
            Exit Reason: NATIVE_CRASH (native library, may include detail)
            Exit Status: 11
            Description: /data/private/secret https://example.test/?access_token=secret
            App Version: 1.2.22
            Android OS: 16 (SDK 36)
            Device: PRIVATE DEVICE
            Tombstone / Native Trace:
            private data in a tombstone
        """.trimIndent()
        val summary = CrashReportSummary.summarize(raw)
        assertTrue(summary.contains("Type: Historical exit"))
        assertTrue(summary.contains("Timestamp: 2026-01-01 01:02:03.004"))
        assertTrue(summary.contains("Exit reason: NATIVE_CRASH"))
        assertTrue(summary.contains("Exit status: 11"))
        listOf("private", "secret", "http", "DEVICE", "PID", "tombstone", "Description", "1.2.22").forEach { assertFalse(it, summary.contains(it, ignoreCase = true)) }
        assertEquals(summary, CrashReportSummary.summarize(summary))
    }

    @Test fun exceptionUsesAllowlistedFramesAndNoUntrustedMessages() {
        val raw = """
            === VELUNARA BROWSER UNCAUGHT CRASH ===
            Timestamp: 2026-01-01 01:02:03.004
            Exception: java.lang.IllegalStateException
            App Version: 1.2.22
            Android OS: (SDK 36)
            Message: account@example.test
            https://secret.invalid/
        """.trimIndent()
        val frames = listOf(
            StackTraceElement("com.velunara.browser.TabManager", "open", "/private/path.kt", 42),
            StackTraceElement("user.private.name", "open", "private.kt", 50)
        )
        val summary = CrashReportSummary.summarize(raw, frames)
        assertTrue(summary.contains("Exception class: java.lang.IllegalStateException"))
        assertTrue(summary.contains("Frame: com.velunara.browser.TabManager#open:42"))
        assertTrue(summary.contains("Android API: 36"))
        assertTrue(summary.contains("App version: 1.2.22"))
        assertFalse(summary.contains("private"))
        assertFalse(summary.contains("example"))
        assertFalse(summary.contains("http"))
        assertEquals(summary, CrashReportSummary.summarize(summary))
    }

    @Test fun unknownAndInjectedLegacyContentCannotEscapeAllowlist() {
        val raw = "private URL https://example.test/private\nMessage: password\nFrame: com.velunara.X#run:1"
        assertFalse(CrashReportSummary.isRecognized(raw))
        assertEquals("=== VELUNARA CRASH SUMMARY ===\nType: Unknown", CrashReportSummary.summarize(raw))
    }

    @Test fun retainsDismissedReportAcrossStoreReloadAndDeduplicates() {
        val d = folder.newFolder()
        val now = System.currentTimeMillis()
        val report = historical(now)
        assertTrue(CrashHistoryStore(d) { now }.remember(report))
        assertTrue(CrashHistoryStore(d) { now }.remember(report))
        assertEquals(listOf(report), CrashHistoryStore(d) { now }.entries())
        assertEquals(1, d.listFiles()!!.size)
    }

    @Test fun historyKeepsNewestTwentyAndPrunesExpiredSummaries() {
        val d = folder.newFolder()
        var now = System.currentTimeMillis()
        val store = CrashHistoryStore(d) { now }
        repeat(23) {
            assertTrue(store.remember(historical(now)))
            now += 1000
        }
        assertEquals(20, store.entries().size)
        assertFalse(store.entries().any { it.contains(time(now - 23_000)) })
        now += CrashHistoryStore.RETENTION_MILLIS + 1000
        assertTrue(store.entries().isEmpty())
        assertFalse(store.remember(historical(now - CrashHistoryStore.RETENTION_MILLIS - 1000)))
    }

    @Test fun clearsOnlyCrashSummaryFiles() {
        val d = folder.newFolder()
        val now = System.currentTimeMillis()
        val unrelatedFile = File(d, "unrelated.txt").apply { writeText("keep") }
        val store = CrashHistoryStore(d) { now }
        store.remember(historical(now))
        store.clear()
        assertTrue(store.entries().isEmpty())
        assertEquals("keep", unrelatedFile.readText())
    }

    @Test fun deduplicatesOnlyMatchingJvmHistoricalExit() {
        val now = System.currentTimeMillis()
        val java = "=== VELUNARA CRASH SUMMARY ===\nType: Uncaught exception\nTimestamp: ${time(now)}"
        assertTrue(CrashReportSummary.duplicatesJvmExit(listOf(java), now + 3000, "FATAL_CRASH"))
        assertFalse(CrashReportSummary.duplicatesJvmExit(listOf(java), now + 3000, "NATIVE_CRASH"))
        assertFalse(CrashReportSummary.duplicatesJvmExit(listOf(java), now + 10000, "FATAL_CRASH"))
        assertFalse(CrashReportSummary.duplicatesJvmExit(listOf(historical(now)), now + 1000, "FATAL_CRASH"))
    }
}
