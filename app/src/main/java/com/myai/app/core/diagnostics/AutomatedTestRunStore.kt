package com.myai.app.core.diagnostics

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Stores privacy-safe automated test runs in app-private storage.
 * Each check is persisted as it completes, so an interrupted run remains visible.
 */
internal class AutomatedTestRunStore(private val file: File) {
    @Synchronized
    fun beginRun(startedAt: Long = System.currentTimeMillis()): String {
        val run = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("startedAt", startedAt)
            .put("status", RUNNING)
            .put("checks", JSONArray())
        val runs = readRuns()
        runs.put(run)
        writeRuns(trim(runs))
        return run.getString("id")
    }

    @Synchronized
    fun recordCheck(runId: String, name: String, status: String, detail: String) {
        require(name.matches(CHECK_NAME)) { "Check names must be safe identifiers" }
        require(status in CHECK_STATUSES) { "Unsupported check status" }
        require(detail.length <= MAX_DETAIL_LENGTH && !detail.contains('\n')) {
            "Check detail must be a short single-line status"
        }
        val runs = readRuns()
        val run = findRun(runs, runId) ?: return
        run.getJSONArray("checks").put(
            JSONObject()
                .put("name", name)
                .put("status", status)
                .put("detail", detail)
        )
        writeRuns(trim(runs))
    }

    @Synchronized
    fun finishRun(runId: String, completedAt: Long = System.currentTimeMillis()) {
        val runs = readRuns()
        val run = findRun(runs, runId) ?: return
        run.put("status", COMPLETE).put("completedAt", completedAt)
        writeRuns(trim(runs))
    }

    /** Marks runs left active by a previous process as interrupted. */
    @Synchronized
    fun markAbandonedRunsInterrupted(at: Long = System.currentTimeMillis()) {
        val runs = readRuns()
        var changed = false
        for (index in 0 until runs.length()) {
            val run = runs.optJSONObject(index) ?: continue
            if (run.optString("status") == RUNNING) {
                run.put("status", INTERRUPTED).put("interruptedAt", at)
                changed = true
            }
        }
        if (changed) writeRuns(runs)
    }

    @Synchronized
    fun loadRuns(): List<JSONObject> {
        val runs = readRuns()
        return (0 until runs.length()).map { index ->
            JSONObject(runs.getJSONObject(index).toString())
        }
    }

    private fun findRun(runs: JSONArray, id: String): JSONObject? {
        for (index in 0 until runs.length()) {
            val run = runs.optJSONObject(index) ?: continue
            if (run.optString("id") == id) return run
        }
        return null
    }

    private fun readRuns(): JSONArray = runCatching {
        if (!file.exists()) JSONArray() else JSONArray(file.readText())
    }.getOrElse {
        // Preserve an unreadable original file rather than silently overwriting it.
        throw IllegalStateException("Automated test history is unreadable; original data was preserved.", it)
    }

    private fun writeRuns(runs: JSONArray) {
        file.parentFile?.mkdirs()
        val temporary = File(file.parentFile, "${file.name}.tmp")
        temporary.writeText(runs.toString())
        try {
            java.nio.file.Files.move(
                temporary.toPath(),
                file.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE
            )
        } catch (error: Exception) {
            temporary.delete()
            throw IllegalStateException("Could not save automated test history.", error)
        }
    }

    private fun trim(runs: JSONArray): JSONArray {
        val first = (runs.length() - MAX_RUNS).coerceAtLeast(0)
        return JSONArray().also { trimmed ->
            for (index in first until runs.length()) {
                trimmed.put(runs.getJSONObject(index))
            }
        }
    }

    companion object {
        const val RUNNING = "RUNNING"
        const val COMPLETE = "COMPLETE"
        const val INTERRUPTED = "INTERRUPTED"
        const val PASS = "PASS"
        const val WARN = "WARN"
        const val FAIL = "FAIL"
        const val BLOCKED = "BLOCKED"
        const val NOT_INTEGRATED = "NOT_INTEGRATED"
        private const val MAX_RUNS = 20
        private const val MAX_DETAIL_LENGTH = 120
        private val CHECK_NAME = Regex("[a-z0-9_]{1,48}")
        private val CHECK_STATUSES = setOf(PASS, WARN, FAIL, BLOCKED, NOT_INTEGRATED)
    }
}
