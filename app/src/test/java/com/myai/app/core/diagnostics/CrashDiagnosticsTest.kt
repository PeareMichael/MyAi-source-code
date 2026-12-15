package com.myai.app.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class CrashDiagnosticsTest {
    @Test
    fun handlerWritesBoundedCrashDetailsWithoutExceptionMessageAndDelegates() {
        val directory = Files.createTempDirectory("myai-crash").toFile()
        var delegated = false
        val handler = CrashDiagnosticsHandler(
            directory.resolve("crash.txt"),
            Thread.UncaughtExceptionHandler { _, _ -> delegated = true }
        )
        val error = IllegalStateException("private message must not be exported")
        error.stackTrace = (1..30).map {
            StackTraceElement("example.Frame$it", "method", "Frame.kt", it)
        }.toTypedArray()

        try {
            handler.uncaughtException(Thread.currentThread(), error)

            val report = directory.resolve("crash.txt").readText()
            assertTrue(report.contains("Thread: ${Thread.currentThread().name}"))
            assertTrue(report.contains("Exception: java.lang.IllegalStateException"))
            assertFalse(report.contains("private message must not be exported"))
            assertEquals(24, report.lines().count { it.startsWith("example.Frame") })
            assertTrue(delegated)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun updatingCrashDestinationUsesOnlyTheLatestFile() {
        val directory = Files.createTempDirectory("myai-crash").toFile()
        val first = directory.resolve("first.txt")
        val second = directory.resolve("second.txt")
        val handler = CrashDiagnosticsHandler(first, null)

        try {
            handler.updateCrashFile(second)
            handler.uncaughtException(Thread.currentThread(), IllegalArgumentException())

            assertFalse(first.exists())
            assertTrue(second.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun installingAgainAfterActivityRecreationDoesNotWrapMyAiHandlerAgain() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        val directory = Files.createTempDirectory("myai-crash-install").toFile()

        try {
            CrashDiagnostics.install(directory.resolve("first.txt"))
            val firstInstalled = Thread.getDefaultUncaughtExceptionHandler()

            CrashDiagnostics.install(directory.resolve("second.txt"))

            assertSame(firstInstalled, Thread.getDefaultUncaughtExceptionHandler())
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
            directory.deleteRecursively()
        }
    }
}
