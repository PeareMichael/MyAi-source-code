package com.myai.app.core.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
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
    fun build(textToSpeechReady: Boolean): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memoryInfo)
        val storage = StatFs(context.filesDir.absolutePath)
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val prefs = context.getSharedPreferences("myai", Context.MODE_PRIVATE)
        val orientationSaved = prefs.getBoolean("orientation_saved", false)
        val memoryCount = memoryRecordCountLabel(prefs.getString("memories", "[]"))

        val snapshot = DiagnosticsReportSnapshot(
            generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.UK).format(Date()),
            versionLabel = "${packageInfo.versionName} (${packageInfo.versionCode})",
            packageName = context.packageName,
            buildType = if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) "debug" else "release",
            manufacturerModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            abis = Build.SUPPORTED_ABIS.joinToString(),
            totalRamMb = memoryInfo.totalMem / 1048576,
            availableRamMb = memoryInfo.availMem / 1048576,
            lowMemory = memoryInfo.lowMemory,
            appStorageFreeMb = storage.availableBytes / 1048576,
            textToSpeechReady = textToSpeechReady,
            orientationSaved = orientationSaved,
            memoryCountLabel = memoryCount,
            recentEvents = eventLogger.recentEvents(),
            crashReportLabel = crashReportLabel(java.io.File(context.filesDir, "myai-last-crash.txt"))
        )
        return DiagnosticsReportFormatter.format(snapshot)
    }
}
