package com.myai.app.core.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsReportFormatterTest {
    @Test
    fun reportIncludesApprovedOperationalFieldsAndPrivacyDisclosure() {
        val report = DiagnosticsReportFormatter.format(sampleSnapshot())

        listOf(
            "MYAI 2.0 DIAGNOSTICS",
            "Version: 0.2.0 (2)",
            "Package: com.myai.app",
            "Build: debug",
            "Manufacturer/model: Samsung SM-A145P",
            "Android: 15 (API 35)",
            "RAM total/available MB: 4096/2048",
            "Text-to-speech: true",
            "Orientation saved: true",
            "Memory store: 3 records",
            "12:00:00 app_started",
            "No recorded uncaught crash",
            "[PRIVACY]",
            "credentials are not collected"
        ).forEach { assertTrue("Missing expected report field: $it", report.contains(it)) }
    }

    @Test
    fun reportDoesNotIntroduceMemoryOrConversationContentFields() {
        val report = DiagnosticsReportFormatter.format(sampleSnapshot())

        assertFalse(report.contains("Memory contents:"))
        assertFalse(report.contains("Orientation answers:"))
        assertFalse(report.contains("Conversation transcript:"))
        assertFalse(report.contains("User message:"))\n        assertFalse(report.contains("Private orientation answer"))
    }


    @Test
    fun reportIncludesStoredTestHistoryWithoutRerunningIt() {
        val report = DiagnosticsReportFormatter.format(
            sampleSnapshot(),
            listOf("Run 123 [COMPLETE]", "  orientation_data: PASS — Five answers stored")
        )
        assertTrue(report.contains("[AUTOMATED TEST HISTORY]"))
        assertTrue(report.contains("Run 123 [COMPLETE]"))
        assertTrue(report.contains("orientation_data: PASS"))
    }

    private fun sampleSnapshot() = DiagnosticsReportSnapshot(
        generatedAt = "2026-12-15 12:00:00 GMT",
        versionLabel = "0.2.0 (2)",
        packageName = "com.myai.app",
        buildType = "debug",
        manufacturerModel = "Samsung SM-A145P",
        androidVersion = "15 (API 35)",
        abis = "arm64-v8a",
        totalRamMb = 4096,
        availableRamMb = 2048,
        lowMemory = false,
        appStorageFreeMb = 1024,
        textToSpeechReady = true,
        orientationSaved = true,
        memoryCountLabel = "3 records",
        recentEvents = listOf("12:00:00 app_started"),
        crashReportLabel = "No recorded uncaught crash"
    )
}
