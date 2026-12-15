package com.myai.app.core.diagnostics

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stores timestamped app event names for the local diagnostics report.
 *
 * Event values are restricted to short identifiers so accidental free text,
 * conversation content or personal data cannot be written to the event log.
 */
class AppEventLogger(filesDir: File) {
    private val logFile = File(filesDir, LOG_FILE_NAME)
    private val recentEvents = mutableListOf<String>()

    init {
        runCatching {
            if (logFile.exists()) {
                val previous = logFile.readLines().takeLast(MAX_RECENT_EVENTS)
                val sanitized = previous.map(::sanitizeStoredEntry)
                recentEvents.addAll(sanitized)
                if (sanitized != previous) {
                    logFile.writeText(sanitized.joinToString(System.lineSeparator(), postfix = System.lineSeparator()))
                }
            }
        }
    }

    private fun sanitizeStoredEntry(entry: String): String {
        val parts = entry.split(' ', limit = 2)
        val timestamp = parts.firstOrNull()?.takeIf(TIME_PATTERN::matches) ?: INVALID_TIMESTAMP
        val name = parts.getOrNull(1).orEmpty()
        val safeName = sanitizeEventName(name)
        return "$timestamp $safeName"
    }

    private fun sanitizeEventName(name: String): String =
        if (name.length <= MAX_EVENT_NAME_LENGTH && EVENT_NAME_PATTERN.matches(name)) name else INVALID_EVENT_NAME

    @Synchronized
    fun record(name: String) {
        val safeName = sanitizeEventName(name)
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.UK).format(Date())
        val entry = "$stamp $safeName"
        recentEvents.add(entry)
        while (recentEvents.size > MAX_RECENT_EVENTS) recentEvents.removeAt(0)

        runCatching {
            // Re-sanitise disk contents before every rewrite: a changed or
            // partially corrupted file must not reintroduce free text.
            val previous = if (logFile.exists()) {
                logFile.readLines().takeLast(MAX_RECENT_EVENTS - 1).map(::sanitizeStoredEntry)
            } else {
                emptyList()
            }
            logFile.writeText((previous + entry).joinToString(System.lineSeparator(), postfix = System.lineSeparator()))
        }
    }

    @Synchronized
    fun recentEvents(): List<String> = recentEvents.toList()

    companion object {
        private const val LOG_FILE_NAME = "myai-events.log"
        private const val MAX_RECENT_EVENTS = 30
        private const val MAX_EVENT_NAME_LENGTH = 48
        private const val INVALID_EVENT_NAME = "invalid_event"
        private const val INVALID_TIMESTAMP = "00:00:00"
        private val EVENT_NAME_PATTERN = Regex("[a-z0-9_]+")
        private val TIME_PATTERN = Regex("\\d{2}:\\d{2}:\\d{2}")
    }
}
