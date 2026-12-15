package com.myai.app.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class CrashReportDiagnosticsTest {
    @Test
    fun missingCrashFileReportsNoRecordedCrash() {
        val directory = Files.createTempDirectory("myai-crash-report").toFile()
        try {
            assertEquals(
                "No recorded uncaught crash",
                crashReportLabel(directory.resolve("missing.txt"))
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun crashReportIsBoundedToTheConfiguredCharacterLimit() {
        val directory = Files.createTempDirectory("myai-crash-report").toFile()
        val crashFile = directory.resolve("crash.txt")
        try {
            crashFile.writeText("x".repeat(100))
            assertEquals("x".repeat(24), crashReportLabel(crashFile, 24))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun unreadableCrashPathDoesNotThrowOrExposeFilesystemDetails() {
        val directory = Files.createTempDirectory("myai-crash-report").toFile()
        try {
            assertTrue(directory.exists())
            assertEquals(
                "Unavailable — crash report could not be read",
                crashReportLabel(directory)
            )
        } finally {
            directory.deleteRecursively()
        }
    }
}
