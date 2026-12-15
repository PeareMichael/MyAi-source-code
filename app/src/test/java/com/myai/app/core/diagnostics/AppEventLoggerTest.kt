package com.myai.app.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class AppEventLoggerTest {
    @Test
    fun recordKeepsOnlyTheLatestThirtyEventsInMemoryAndOnDisk() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val logger = AppEventLogger(directory)

            repeat(35) { logger.record("event_${it + 1}") }

            val recent = logger.recentEvents()
            val persisted = directory.resolve("myai-events.log").readLines()
            assertEquals(30, recent.size)
            assertTrue(recent.first().endsWith("event_6"))
            assertTrue(recent.last().endsWith("event_35"))
            assertEquals(30, persisted.size)
            assertTrue(persisted.first().endsWith("event_6"))
            assertTrue(persisted.last().endsWith("event_35"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun newLoggerRestoresLatestPersistedEvents() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val firstSession = AppEventLogger(directory)
            firstSession.record("app_started")
            firstSession.record("orientation_completed")

            val nextSession = AppEventLogger(directory)

            assertEquals(firstSession.recentEvents(), nextSession.recentEvents())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun recordPersistsEventNamesWithTimestamps() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val logger = AppEventLogger(directory)

            logger.record("app_started")

            val line = directory.resolve("myai-events.log").readText().trim()
            assertTrue(line.matches(Regex("\\d{2}:\\d{2}:\\d{2} app_started")))
            assertEquals(line, logger.recentEvents().single())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun failedFileWriteDoesNotPreventInMemoryEventRecording() {
        val notADirectory = Files.createTempFile("myai-events", ".tmp").toFile()
        try {
            val logger = AppEventLogger(notADirectory)

            logger.record("app_started")

            assertEquals(1, logger.recentEvents().size)
            assertTrue(logger.recentEvents().single().endsWith("app_started"))
        } finally {
            notADirectory.delete()
        }
    }

    @Test
    fun restoringLegacyFreeTextEventsSanitizesTheExistingLogFile() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val log = directory.resolve("myai-events.log")
            log.writeText("12:00:00 user email alice@example.com\\n13:00:00 token=private-secret\\n")

            val logger = AppEventLogger(directory)

            assertEquals("Restored events: ${logger.recentEvents()}; file exists=${log.exists()}", 2, logger.recentEvents().size)
            assertTrue(logger.recentEvents().all { it.endsWith("invalid_event") })
            val sanitizedFile = log.readText()
            assertTrue(!sanitizedFile.contains("alice@example.com"))
            assertTrue(!sanitizedFile.contains("private-secret"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun freeTextAndOverlongEventNamesAreNotPersisted() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val logger = AppEventLogger(directory)

            logger.record("user email alice@example.com")
            logger.record("token=private-secret")
            logger.record("x".repeat(49))

            val persisted = directory.resolve("myai-events.log").readLines()
            assertEquals(3, persisted.size)
            assertTrue(persisted.all { it.endsWith("invalid_event") })
            assertTrue(persisted.none { it.contains("alice") || it.contains("private-secret") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun recordResanitizesDiskEntriesChangedAfterLoggerInitialisation() {
        val directory = Files.createTempDirectory("myai-events").toFile()
        try {
            val log = directory.resolve("myai-events.log")
            val logger = AppEventLogger(directory)
            log.writeText("12:00:00 user email alice@example.com\\n13:00:00 token=private-secret\\n")

            logger.record("app_resumed")

            val persisted = log.readText()
            assertTrue(!persisted.contains("alice@example.com"))
            assertTrue(!persisted.contains("private-secret"))
            assertTrue(persisted.contains("invalid_event"))
            assertTrue(persisted.contains("app_resumed"))
        } finally {
            directory.deleteRecursively()
        }
    }
}
