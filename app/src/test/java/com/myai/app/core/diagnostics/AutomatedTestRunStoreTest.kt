package com.myai.app.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test
import java.io.File
import java.nio.file.Files

class AutomatedTestRunStoreTest {
    @Test
    fun storesMultipleRunsAndRetainsOnlyLatestTwenty() {
        val directory = Files.createTempDirectory("myai-test-runs").toFile()
        val store = AutomatedTestRunStore(File(directory, "runs.json"))

        repeat(22) { index ->
            val id = store.beginRun(index.toLong() + 1)
            store.recordCheck(id, "storage_writable", AutomatedTestRunStore.PASS, "App storage available")
            store.finishRun(id, index.toLong() + 100)
        }

        val runs = store.loadRuns()
        assertEquals(20, runs.size)
        assertEquals(3L, runs.first().getLong("startedAt"))
        assertEquals(22L, runs.last().getLong("startedAt"))
        directory.deleteRecursively()
    }

    @Test
    fun createsDistinctRunIdsWhenRunsStartAtTheSameTime() {
        val directory = Files.createTempDirectory("myai-run-id").toFile()
        val store = AutomatedTestRunStore(File(directory, "runs.json"))
        val first = store.beginRun(123)
        val second = store.beginRun(123)
        assertTrue(first != second)
        assertEquals(2, store.loadRuns().size)
        directory.deleteRecursively()
    }

    @Test
    fun persistsPartialRunAndDoesNotMarkItCompleteAutomatically() {
        val directory = Files.createTempDirectory("myai-partial-run").toFile()
        val file = File(directory, "runs.json")
        val store = AutomatedTestRunStore(file)
        val id = store.beginRun(123)
        store.recordCheck(id, "orientation_data", AutomatedTestRunStore.PASS, "Five answers stored")

        val recovered = AutomatedTestRunStore(file).loadRuns().single()
        assertEquals(AutomatedTestRunStore.RUNNING, recovered.getString("status"))
        assertEquals(1, recovered.getJSONArray("checks").length())
        directory.deleteRecursively()
    }

    @Test
    fun marksPreviousProcessRunsAsInterruptedWithoutLosingChecks() {
        val directory = Files.createTempDirectory("myai-interrupted-run").toFile()
        val file = File(directory, "runs.json")
        val store = AutomatedTestRunStore(file)
        val id = store.beginRun(456)
        store.recordCheck(id, "orientation_data", AutomatedTestRunStore.PASS, "Five answers stored")

        AutomatedTestRunStore(file).markAbandonedRunsInterrupted(789)
        val recovered = AutomatedTestRunStore(file).loadRuns().single()
        assertEquals(AutomatedTestRunStore.INTERRUPTED, recovered.getString("status"))
        assertEquals(1, recovered.getJSONArray("checks").length())
        assertEquals(789L, recovered.getLong("interruptedAt"))
        directory.deleteRecursively()
    }

    @Test
    fun rejectsUnsafeCheckNamesAndDetails() {
        val directory = Files.createTempDirectory("myai-safe-run").toFile()
        val store = AutomatedTestRunStore(File(directory, "runs.json"))
        val id = store.beginRun(1)
        assertThrows(IllegalArgumentException::class.java) {
            store.recordCheck(id, "user message", AutomatedTestRunStore.PASS, "safe")
        }
        assertThrows(IllegalArgumentException::class.java) {
            store.recordCheck(id, "storage_writable", AutomatedTestRunStore.PASS, "line one\nline two")
        }
        directory.deleteRecursively()
    }

    @Test
    fun refusesToOverwriteCorruptedHistory() {
        val directory = Files.createTempDirectory("myai-corrupt-run").toFile()
        val file = File(directory, "runs.json").apply { writeText("not-json") }
        val store = AutomatedTestRunStore(file)
        assertThrows(IllegalStateException::class.java) { store.beginRun(1) }
        assertTrue(file.readText() == "not-json")
        directory.deleteRecursively()
    }
}
