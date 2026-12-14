package com.myai.app.core.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds a privacy-bounded diagnostic snapshot for an explicit user export.
 * Memory contents and orientation answers are deliberately excluded.
 */
class DiagnosticsReportBuilder(
    private val context: Context,
    private val eventLogger: AppEventLogger
) {
    companion object {
        private const val MAX_CRASH_REPORT_CHARS = 8_192
    }
    fun build(textToSpeechReady: Boolean): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memoryInfo)
        val storage = StatFs(context.filesDir.absolutePath)
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val prefs = context.getSharedPreferences("myai", Context.MODE_PRIVATE)
        val orientationSaved = prefs.getBoolean("orientation_saved", false)
        val memoryCount = runCatching {
            JSONArray(prefs.getString("memories", "[]")).length()
        }.getOrDefault(0)

        return buildString {
            appendLine("MYAI 2.0 DIAGNOSTICS")
            appendLine("Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.UK).format(Date())}")
            appendLine("[APP]")
            appendLine("Version: ${packageInfo.versionName} (${packageInfo.versionCode})")
            appendLine("Package: ${context.packageName}")
            appendLine("Build: ${if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) "debug" else "release"}")
            appendLine("[DEVICE]")
            appendLine("Manufacturer/model: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("RAM total/available MB: ${memoryInfo.totalMem / 1048576}/${memoryInfo.availMem / 1048576}")
            appendLine("Low memory: ${memoryInfo.lowMemory}")
            appendLine("App storage free MB: ${storage.availableBytes / 1048576}")
            appendLine("[MODULE STATUS]")
            appendLine("UI: available")
            appendLine("Text-to-speech: $textToSpeechReady")
            appendLine("Orientation saved: $orientationSaved")
            appendLine("Local memory records: $memoryCount")
            appendLine("Offline AI brain: not yet integrated")
            appendLine("Secure asset patch manager: not yet integrated")
            appendLine("[RECENT EVENTS]")
            eventLogger.recentEvents().forEach { appendLine(it) }
            appendLine("[LAST CRASH]")
            val crashFile = java.io.File(context.filesDir, "myai-last-crash.txt")
            appendLine(if (crashFile.exists()) crashFile.readText().take(MAX_CRASH_REPORT_CHARS) else "No recorded uncaught crash")
            appendLine("[PRIVACY]")
            appendLine("Conversation text, contacts, location, accounts, serial/IMEI and credentials are not collected.")
            appendLine("Crash details may include the thread name and up to 24 app stack frames; exception messages are omitted.")
            appendLine("This report does not collect conversation text, memory contents, contacts, location, accounts, serial/IMEI or credentials.")
        }
    }
}
