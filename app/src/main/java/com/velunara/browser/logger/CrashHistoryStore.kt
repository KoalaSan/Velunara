package com.velunara.browser.logger

import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

/** Privacy allowlist: never copy arbitrary description, tombstone, messages, logs or device identifiers. */
internal object CrashReportSummary {
    private const val HEADER = "=== VELUNARA CRASH SUMMARY ==="
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}\\.[0-9]{3}")
    private val versionPattern = Regex("[0-9]+(?:\\.[0-9]+){0,4}(?:[-+][A-Za-z0-9.-]{1,24})?")
    private val classPattern = Regex("[A-Za-z_$][A-Za-z0-9_.$]{0,180}")
    private val allowedReasons = setOf("NATIVE_CRASH", "FATAL_CRASH", "APPLICATION_NOT_RESPONDING", "SIGNALED_TERMINATION")
    private val allowedKinds = setOf("Historical exit", "Uncaught exception", "Process termination", "Unknown")

    fun summarize(raw: String?, frames: List<StackTraceElement> = emptyList()): String {
        val lines = raw.orEmpty().take(16384).lineSequence().take(40).toList()
        val first = lines.firstOrNull().orEmpty()
        val canonical = first == HEADER
        // Legacy headers have a fixed layout. Never inspect a raw message or trace for fields.
        val head = if (canonical) lines else lines.takeWhile { !it.startsWith("Message:") && !it.startsWith("Description:") && !it.startsWith("Details:") && it.isNotBlank() }
        fun field(name: String): String? = head.firstOrNull { it.startsWith("$name: ") }?.substringAfter(": ")
        val kind = when (first) {
            HEADER -> field("Type")?.takeIf { it in allowedKinds } ?: "Unknown"
            "=== VELUNARA BROWSER HISTORICAL NATIVE / PROCESS CRASH ===" -> "Historical exit"
            "=== VELUNARA BROWSER UNCAUGHT CRASH ===" -> "Uncaught exception"
            "=== VELUNARA BROWSER PROCESS CRASH / TERMINATION ===" -> "Process termination"
            else -> "Unknown"
        }
        // Only allow application/framework symbols. No file paths or arbitrary text.
        fun isCodeSymbol(name: String) = classPattern.matches(name) &&
            listOf("com.velunara.", "org.mozilla.", "android.", "androidx.", "java.", "kotlin.", "kotlinx.").any(name::startsWith)
        val framePattern = Regex("([A-Za-z_$][A-Za-z0-9_.$]{0,180})#([A-Za-z_$][A-Za-z0-9_$<>]{0,100}|<init>|<clinit>):(-?[0-9]{1,7})")
        fun validFrame(frame: String): Boolean {
            val m = framePattern.matchEntire(frame) ?: return false
            return isCodeSymbol(m.groupValues[1])
        }
        val safeFrames = if (canonical) {
            lines.filter { it.startsWith("Frame: ") }.map { it.substringAfter(": ") }.filter(::validFrame)
        } else {
            frames.map { "${it.className}#${it.methodName}:${it.lineNumber}" }.filter(::validFrame)
        }
        return buildString {
            appendLine(HEADER)
            appendLine("Type: $kind")
            field("Timestamp")?.takeIf(datePattern::matches)?.let { appendLine("Timestamp: $it") }
            field("Exit reason")?.takeIf { it in allowedReasons }?.let { appendLine("Exit reason: $it") }
                ?: field("Exit Reason")?.substringBefore(' ')?.takeIf { it in allowedReasons }?.let { appendLine("Exit reason: $it") }
            (field("Exit status") ?: field("Exit Status"))?.takeIf { it.matches(Regex("-?[0-9]{1,5}")) }?.let { appendLine("Exit status: $it") }
            (field("Exception class") ?: field("Exception"))?.takeIf(::isCodeSymbol)?.let { appendLine("Exception class: $it") }
            (field("App version") ?: field("App Version"))?.takeIf(versionPattern::matches)?.let { appendLine("App version: $it") }
            val api = field("Android API") ?: field("Android OS")?.let { Regex("\\(SDK ([0-9]{1,3})\\)$").find(it)?.groupValues?.get(1) }
            api?.takeIf { it.matches(Regex("[0-9]{1,3}")) }?.let { appendLine("Android API: $it") }
            safeFrames.distinct().take(12).forEach { appendLine("Frame: $it") }
        }.trimEnd()
    }

    /** The recorded time is local wall-clock data, not a claim that the crash occurred now. */
    fun timestampMillis(summary: String): Long? {
        val stamp = summarize(summary).lineSequence().firstOrNull { it.startsWith("Timestamp: ") }?.substringAfter(": ") ?: return null
        return runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).apply { isLenient = false }.parse(stamp)?.time }.getOrNull()
    }

    fun isRecognized(summary: String) = summarize(summary).lineSequence().any { it == "Type: Historical exit" || it == "Type: Uncaught exception" || it == "Type: Process termination" }

    /** Avoid a second popup for Android’s later exit record of an already saved JVM exception. */
    fun duplicatesJvmExit(history: List<String>, timestamp: Long, reason: String): Boolean =
        reason == "FATAL_CRASH" && history.any { report ->
            val safe = summarize(report)
            val earlier = timestampMillis(safe)
            safe.lineSequence().any { it == "Type: Uncaught exception" } && earlier != null && kotlin.math.abs(timestamp - earlier) <= 5000L
        }
}

/** App-private, bounded summaries only, one immutable file per deduplicated record. */
internal class CrashHistoryStore(private val directory: File, private val now: () -> Long = System::currentTimeMillis) {
    companion object {
        const val MAX_RECORDS = 20
        const val RETENTION_MILLIS = 14L * 24L * 60L * 60L * 1000L
        private val namePattern = Regex("[a-f0-9]{64}\\.txt")
    }

    @Synchronized
    fun remember(raw: String?): Boolean {
        val safe = CrashReportSummary.summarize(raw)
        if (!CrashReportSummary.isRecognized(safe)) return false
        val current = now()
        val time = CrashReportSummary.timestampMillis(safe)
        if (time != null && (time < current - RETENTION_MILLIS || time > current + 60_000L)) return false
        if (!directory.exists() && !directory.mkdirs()) return false
        prune()
        val name = MessageDigest.getInstance("SHA-256").digest(safe.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.US, it.toInt() and 0xff) } + ".txt"
        val target = File(directory, name)
        if (target.isFile) return true
        val tmp = File.createTempFile("crash-", ".tmp", directory)
        return try {
            tmp.writeText(safe, Charsets.UTF_8)
            tmp.setLastModified(current)
            (tmp.renameTo(target) || target.isFile).also { prune() }
        } finally {
            tmp.delete()
        }
    }

    @Synchronized
    fun entries(): List<String> {
        prune()
        return files().sortedByDescending { it.lastModified() }.mapNotNull { file ->
            runCatching { file.bufferedReader(Charsets.UTF_8).use { it.readText().take(16384) } }.getOrNull()
                ?.let { CrashReportSummary.summarize(it) }?.takeIf(CrashReportSummary::isRecognized)
        }
    }

    @Synchronized
    fun clear() { files().forEach { it.delete() } }

    private fun files(): List<File> = directory.listFiles { file -> file.isFile && namePattern.matches(file.name) }?.toList().orEmpty()

    private fun prune() {
        val cutoff = now() - RETENTION_MILLIS
        files().filter { it.lastModified() < cutoff }.forEach { it.delete() }
        files().sortedByDescending { it.lastModified() }.drop(MAX_RECORDS).forEach { it.delete() }
    }
}
