package com.myai.app.core.diagnostics

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stores timestamped app event names for the local diagnostics report.
 *
 * Only caller-supplied event identifiers are recorded; this class must not
 * receive conversation text, memory contents, credentials or personal data.
 */
class AppEventLogger(filesDir: File) {
    private val logFile = File(filesDir, LOG_FILE_NAME)
    private val recentEvents = mutableListOf<String>()

    init {
        runCatching {
            if (logFile.exists()) {
                recentEvents.addAll(logFile.readLines().takeLast(MAX_RECENT_EVENTS))
            }
        }
    }

    @Synchronized
    fun record(name: String) {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.UK).format(Date())
        val entry = "$stamp $name"
        recentEvents.add(entry)
        while (recentEvents.size > MAX_RECENT_EVENTS) recentEvents.removeAt(0)

        runCatching {
            val previous = if (logFile.exists()) logFile.readLines().takeLast(MAX_RECENT_EVENTS - 1) else emptyList()
            logFile.writeText((previous + entry).joinToString(System.lineSeparator(), postfix = System.lineSeparator()))
        }
    }

    @Synchronized
    fun recentEvents(): List<String> = recentEvents.toList()

    companion object {
        private const val LOG_FILE_NAME = "myai-events.log"
        private const val MAX_RECENT_EVENTS = 30
    }
}
