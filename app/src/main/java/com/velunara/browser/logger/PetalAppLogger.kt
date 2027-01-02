/*
 * MIT License
 * Copyright (c) 2026 Velunara Browser
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT/TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.velunara.browser.logger

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.util.AtomicFile
import androidx.preference.PreferenceManager
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builtin App Logger & Crash Reporting Engine for Velunara Browser.
 *
 * Features:
 * 1. Thread-safe in-memory ring buffer for runtime diagnostic logs.
 * 2. Uncaught Exception interception with persistent disk crash dump (`last_crash.log`).
 * 3. Crash recovery detection on cold launch with Material 3 interactive report prompt.
 * 4. Configurable crash reporting mode ("auto" / "off") inspired by Essentials.
 * 5. Bounded app-private crash history and export of reviewed, allowlisted summaries only.
 * 6. Direct GitHub issue draft with sanitized crash summary; the user decides whether to submit.
 */
object VelunaraAppLogger {

    private const val TAG = "VelunaraAppLogger"
    private const val MAX_IN_MEMORY_LOGS = 500
    private const val CRASH_LOG_FILENAME = "last_crash.log"
    const val PREF_CRASH_REPORT_MODE = "sp_crash_report_mode" // "auto" or "off"

    private fun diagnosticsEnabled(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PREF_CRASH_REPORT_MODE, "off") == "auto"

    private const val PREF_LAST_CLEAN_EXIT_TIME = "sp_last_clean_exit_timestamp"
    private const val PREF_LAST_HANDLED_EXIT_TIME = "sp_last_handled_exit_timestamp"

    private val logBuffer = ConcurrentLinkedQueue<String>()
    private val crashTraces = ConcurrentLinkedQueue<String>()

    private var defaultUncaughtHandler: Thread.UncaughtExceptionHandler? = null
    @Volatile private var lastCrashReport: String? = null

    private fun historyStore(context: Context) = CrashHistoryStore(File(context.noBackupFilesDir, "velunara_crash_history_v1"))

    private fun rememberCrash(context: Context, report: String?): Boolean = runCatching {
        historyStore(context).remember(report)
    }.getOrDefault(false)

    @JvmStatic fun getCrashHistory(context: Context): List<String> = runCatching {
        historyStore(context).entries()
    }.getOrDefault(emptyList())

    @JvmStatic fun eraseCrashHistory(context: Context) {
        lastCrashReport = null
        runCatching { AtomicFile(File(context.filesDir, CRASH_LOG_FILENAME)).delete() }
        runCatching { historyStore(context).clear() }
        crashTraces.clear()
    }

    /** Keep only sanitized diagnostics on disk and preserve the original crash handler. */
    private fun persistCrashReport(context: Context, report: String): Boolean {
        val safe = CrashReportSummary.summarize(report)
        lastCrashReport = safe
        rememberCrash(context, safe)
        return try {
            val atomic = AtomicFile(File(context.filesDir, CRASH_LOG_FILENAME))
            val out = atomic.startWrite()
            try {
                out.write(safe.toByteArray(Charsets.UTF_8))
                atomic.finishWrite(out)
            } catch (e: Throwable) {
                atomic.failWrite(out)
                throw e
            }
            true
        } catch (_: Throwable) {
            Log.w(TAG, "Failed to write local crash summary")
            false
        }
    }

    @JvmStatic
    fun init(context: Context) {
        val appContext = context.applicationContext ?: context

        // 1. Read previous crash report from disk if exists
        try {
            val crashFile = File(appContext.filesDir, CRASH_LOG_FILENAME)
            if (diagnosticsEnabled(appContext) && crashFile.exists()) {
                val content = crashFile.bufferedReader().use { reader ->
                    val buffer = CharArray(16384)
                    val count = reader.read(buffer)
                    if (count > 0) String(buffer, 0, count) else ""
                }
                if (content.isNotBlank()) {
                    // Migrate old opted-in raw logs to a strict summary before showing or exporting.
                    val safe = CrashReportSummary.summarize(content)
                    val occurred = CrashReportSummary.timestampMillis(safe)
                    if (occurred != null && occurred < System.currentTimeMillis() - CrashHistoryStore.RETENTION_MILLIS) {
                        AtomicFile(crashFile).delete()
                    } else {
                        persistCrashReport(appContext, safe)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read crash log from disk", e)
        }

        // 2. On Android 11+ (API 30+), inspect Historical Process Exit Reasons for Native Crashes (e.g. SIGSEGV in libxul/Gecko) or ANRs
        if (diagnosticsEnabled(appContext) && lastCrashReport.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                inspectHistoricalExitReasons(appContext)
            } catch (e: Throwable) {
                Log.w(TAG, "Failed to inspect historical process exit reasons", e)
            }
        }

        // 3. Register global UncaughtExceptionHandler
        if (defaultUncaughtHandler == null) {
            defaultUncaughtHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    handleCrash(appContext, thread, throwable)
                } catch (e: Exception) {
                    Log.e(TAG, "Error recording uncaught crash", e)
                } finally {
                    defaultUncaughtHandler?.uncaughtException(thread, throwable)
                }
            }
            log(TAG, "VelunaraAppLogger initialized successfully")
        }
    }

    /**
     * Inspects Android 11+ ApplicationExitInfo for native crashes (SIGSEGV, SIGBUS, SIGABRT in libxul or runtime)
     * or unhandled ANRs that bypass standard Java UncaughtExceptionHandler.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.R)
    private fun inspectHistoricalExitReasons(context: Context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return
        val exitReasons = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
        if (exitReasons.isEmpty()) return

        val sp = PreferenceManager.getDefaultSharedPreferences(context)
        val lastCleanExitTime = sp.getLong(PREF_LAST_CLEAN_EXIT_TIME, 0L)
        val lastHandledExitTime = sp.getLong(PREF_LAST_HANDLED_EXIT_TIME, 0L)

        val latestAbnormalExit = exitReasons.firstOrNull { exitInfo ->
            // ActivityManager can return records for transient Android/ART helper
            // processes alongside the app's processes. For example,
            // "gpu_disable_art_image_" is not Velunara and must never be surfaced as
            // a Velunara crash report.
            val processName = exitInfo.processName.orEmpty()
            val belongsToVelunara = processName == context.packageName ||
                    processName.startsWith(context.packageName + ":")
            if (!belongsToVelunara) return@firstOrNull false

            // Do not treat transient ART helper processes or isolated tab helpers as app fatal crashes
            if (processName.contains("disable_art_image") || processName.contains("isolatedTab")) {
                return@firstOrNull false
            }

            val isNormalSelfExit = exitInfo.reason == android.app.ApplicationExitInfo.REASON_SIGNALED &&
                    (exitInfo.description?.contains("exit_self", ignoreCase = true) == true ||
                     exitInfo.status == 0 ||
                     exitInfo.status == 9)

            val isCrashOrAnr = when (exitInfo.reason) {
                android.app.ApplicationExitInfo.REASON_CRASH_NATIVE,
                android.app.ApplicationExitInfo.REASON_CRASH,
                android.app.ApplicationExitInfo.REASON_ANR -> true
                android.app.ApplicationExitInfo.REASON_SIGNALED -> !isNormalSelfExit
                else -> false
            }
            isCrashOrAnr && exitInfo.timestamp > lastCleanExitTime && exitInfo.timestamp > lastHandledExitTime &&
                exitInfo.timestamp >= System.currentTimeMillis() - CrashHistoryStore.RETENTION_MILLIS
        } ?: return

        val reasonStr = when (latestAbnormalExit.reason) {
            android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE_CRASH"
            android.app.ApplicationExitInfo.REASON_CRASH -> "FATAL_CRASH"
            android.app.ApplicationExitInfo.REASON_ANR -> "APPLICATION_NOT_RESPONDING"
            android.app.ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED_TERMINATION"
            else -> return
        }

        if (CrashReportSummary.duplicatesJvmExit(getCrashHistory(context), latestAbnormalExit.timestamp, reasonStr)) {
            sp.edit().putLong(PREF_LAST_HANDLED_EXIT_TIME, latestAbnormalExit.timestamp).commit()
            return
        }
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(latestAbnormalExit.timestamp))
        val report = buildString {
            appendLine("=== VELUNARA CRASH SUMMARY ===")
            appendLine("Type: Historical exit")
            appendLine("Timestamp: $timestamp")
            appendLine("Exit reason: $reasonStr")
            appendLine("Exit status: ${latestAbnormalExit.status}")
            // Do not attribute the currently installed version to an older OS exit record.
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
        }
        // Persist before advancing the OS exit cursor; an interrupted save must not silently lose the record.
        if (persistCrashReport(context, report)) {
            sp.edit().putLong(PREF_LAST_HANDLED_EXIT_TIME, latestAbnormalExit.timestamp).commit()
        }
    }

    // Marks clean shutdown timestamp to prevent false-positive crash prompts on next launch.
    @JvmStatic
    fun markCleanExit(context: Context) {
        try {
            val sp = PreferenceManager.getDefaultSharedPreferences(context)
            sp.edit().putLong(PREF_LAST_CLEAN_EXIT_TIME, System.currentTimeMillis()).apply()
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun log(tag: String, message: String) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val entry = "[$timestamp] [$tag] $message"
        Log.i(tag, message)
        logBuffer.add(entry)
        while (logBuffer.size > MAX_IN_MEMORY_LOGS) {
            logBuffer.poll()
        }
    }

    @JvmStatic
    @JvmOverloads
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val sw = StringWriter()
        throwable?.printStackTrace(PrintWriter(sw))
        val stack = sw.toString()
        val entry = "[$timestamp] [WARN] [$tag] $message${if (stack.isNotBlank()) "\n$stack" else ""}"
        Log.w(tag, message, throwable)
        logBuffer.add(entry)
        while (logBuffer.size > MAX_IN_MEMORY_LOGS) {
            logBuffer.poll()
        }
    }

    @JvmStatic
    @JvmOverloads
    fun d(tag: String, message: String, throwable: Throwable? = null) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val entry = "[$timestamp] [DEBUG] [$tag] $message"
        Log.d(tag, message, throwable)
        logBuffer.add(entry)
        while (logBuffer.size > MAX_IN_MEMORY_LOGS) {
            logBuffer.poll()
        }
    }

    @JvmStatic
    @JvmOverloads
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val sw = StringWriter()
        throwable?.printStackTrace(PrintWriter(sw))
        val stack = sw.toString()
        val entry = "[$timestamp] [ERROR] [$tag] $message${if (stack.isNotBlank()) "\n$stack" else ""}"
        Log.e(tag, message, throwable)
        logBuffer.add(entry)
        while (logBuffer.size > MAX_IN_MEMORY_LOGS) {
            logBuffer.poll()
        }
    }

    private fun handleCrash(context: Context, thread: Thread, throwable: Throwable) {
        if (!diagnosticsEnabled(context)) return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        // No exception messages, user input, raw stack trace or recent log buffer.
        val header = buildString {
            appendLine("=== VELUNARA BROWSER UNCAUGHT CRASH ===")
            appendLine("Timestamp: $timestamp")
            appendLine("Exception: ${throwable.javaClass.name}")
            appendLine("App Version: ${try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (_: Throwable) { "Unknown" }}")
            appendLine("Android OS: (SDK ${Build.VERSION.SDK_INT})")
        }
        persistCrashReport(context, CrashReportSummary.summarize(header, throwable.stackTrace.toList()))
    }

    /** Records a process termination locally without arbitrary reason/details strings. */
    @JvmStatic
    fun recordProcessCrash(context: Context, tag: String, reason: String, details: String = "") {
        if (!diagnosticsEnabled(context)) return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val report = buildString {
            appendLine("=== VELUNARA CRASH SUMMARY ===")
            appendLine("Type: Process termination")
            appendLine("Timestamp: $timestamp")
            appendLine("App version: ${try { context.packageManager.getPackageInfo(context.packageName, 0).versionName } catch (_: Throwable) { "Unknown" }}")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
        }
        persistCrashReport(context, report)
    }

    // Checks if a previous crash log is available for user reporting.
    @JvmStatic
    fun hasPendingCrashReport(): Boolean {
        return !lastCrashReport.isNullOrBlank()
    }

    // Retrieves the last crash log content.
    @JvmStatic
    fun getLastCrashReport(): String? {
        return lastCrashReport
    }

    // Dismiss only the startup notice. The bounded, private summary stays in history.
    @JvmStatic
    fun clearPendingCrashReport(context: Context) {
        val pending = lastCrashReport
        val occurred = CrashReportSummary.timestampMillis(pending.orEmpty())
        val expired = occurred != null && occurred < System.currentTimeMillis() - CrashHistoryStore.RETENTION_MILLIS
        val safelyArchived = !diagnosticsEnabled(context) || !CrashReportSummary.isRecognized(pending.orEmpty()) || expired || rememberCrash(context, pending)
        lastCrashReport = null
        // If a valid, recent summary could not be saved, keep the pending file as recovery fallback.
        if (safelyArchived) runCatching { AtomicFile(File(context.filesDir, CRASH_LOG_FILENAME)).delete() }
    }

    // Simulates a test crash for Developer & Debug validation (like Essentials).
    @JvmStatic
    fun simulateCrash() {
        throw RuntimeException("Simulated test crash from Velunara Browser Developer Options")
    }

    // Generates a GitHub Issue URL pre-filled with the crash trace and device diagnostics.
    @JvmStatic
    fun openGitHubCrashIssue(context: Context, crashText: String?) {
        try {
            val title = "Velunara crash report"
            val issueBody = "### Diagnostic summary (review before submitting)\n\n```\n" +
                CrashReportSummary.summarize(crashText) + "\n```\n"
            val reportUrl = com.velunara.browser.util.VelunaraOfficialLinks.ISSUES_URL
            if (!reportUrl.isNullOrBlank()) {
                val encodedTitle = Uri.encode(title.take(120))
                val encodedBody = Uri.encode(issueBody)
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("$reportUrl/new?title=$encodedTitle&body=$encodedBody")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } else {
                // No verified issue tracker yet: let the user review and share the report.
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, title)
                    putExtra(Intent.EXTRA_TEXT, issueBody)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(Intent.createChooser(share, title).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                })
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to share crash report", e)
        }
    }

    @JvmStatic
    fun exportLogsZip(context: Context, reviewedSummaries: List<String>): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val exportDir = File(context.cacheDir, "logs_export").apply { mkdirs() }
        val zipFile = File(exportDir, "velunara_diagnostic_logs_$timestamp.zip")

        // Export the same allowlisted summaries available for review in Settings.
        // Never export raw Logcat, preferences, crash messages, native traces or device identifiers.
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            val summaries = reviewedSummaries.take(CrashHistoryStore.MAX_RECORDS).map { CrashReportSummary.summarize(it) }
            addZipEntry(zos, "velunara_crash_history.txt", summaries.joinToString("\n\n").ifBlank { "No saved crash summaries." })
        }

        return zipFile
    }

    private fun addZipEntry(zos: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    @JvmStatic
    fun shareLogsZip(context: Context, reviewedSummaries: List<String>) {
        try {
            val zipFile = exportLogsZip(context, reviewedSummaries)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Velunara Browser Diagnostic Logs (${zipFile.name})")
                putExtra(Intent.EXTRA_TEXT, "Attached Velunara Browser diagnostic logs ZIP bundle.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export Diagnostic Logs (.zip)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to share logs zip", e)
        }
    }
}
