package com.myai.app.core.diagnostics

/**
 * Values explicitly approved for inclusion in a diagnostics export.
 * This formatter has no access to Context, storage, memory records or user text.
 */
internal data class DiagnosticsReportSnapshot(
    val generatedAt: String,
    val versionLabel: String,
    val packageName: String,
    val buildType: String,
    val manufacturerModel: String,
    val androidVersion: String,
    val abis: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val lowMemory: Boolean,
    val appStorageFreeMb: Long,
    val textToSpeechReady: Boolean,
    val orientationSaved: Boolean,
    val memoryCountLabel: String,
    val recentEvents: List<String>,
    val crashReportLabel: String
)

internal object DiagnosticsReportFormatter {
    fun format(snapshot: DiagnosticsReportSnapshot, testRunHistory: List<String> = emptyList()): String = buildString {
        appendLine("MYAI 2.0 DIAGNOSTICS")
        appendLine("Generated: ${snapshot.generatedAt}")
        appendLine("[APP]")
        appendLine("Version: ${snapshot.versionLabel}")
        appendLine("Package: ${snapshot.packageName}")
        appendLine("Build: ${snapshot.buildType}")
        appendLine("[DEVICE]")
        appendLine("Manufacturer/model: ${snapshot.manufacturerModel}")
        appendLine("Android: ${snapshot.androidVersion}")
        appendLine("ABIs: ${snapshot.abis}")
        appendLine("RAM total/available MB: ${snapshot.totalRamMb}/${snapshot.availableRamMb}")
        appendLine("Low memory: ${snapshot.lowMemory}")
        appendLine("App storage free MB: ${snapshot.appStorageFreeMb}")
        appendLine("[MODULE STATUS]")
        appendLine("UI: available")
        appendLine("Text-to-speech: ${snapshot.textToSpeechReady}")
        appendLine("Orientation saved: ${snapshot.orientationSaved}")
        appendLine("Memory store: ${snapshot.memoryCountLabel}")
        appendLine("Offline AI brain: not yet integrated")
        appendLine("Secure asset patch manager: not yet integrated")
        appendLine("[RECENT EVENTS]")
        snapshot.recentEvents.forEach { appendLine(it) }
        appendLine("[AUTOMATED TEST HISTORY]")\n        if (testRunHistory.isEmpty()) appendLine("No automated test runs stored")\n        testRunHistory.forEach { appendLine(it) }\n        appendLine("[LAST CRASH]")
        appendLine(snapshot.crashReportLabel)
        appendLine("[PRIVACY]")
        appendLine("Conversation text, contacts, location, accounts, serial/IMEI and credentials are not collected.")
        appendLine("Crash details may include the thread name and up to 24 app stack frames; exception messages are omitted.")
        appendLine("This report does not collect conversation text, memory contents, contacts, location, accounts, serial/IMEI or credentials.")
    }
}
