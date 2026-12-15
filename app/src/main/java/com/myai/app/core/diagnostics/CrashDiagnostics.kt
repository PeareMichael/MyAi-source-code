package com.myai.app.core.diagnostics

import java.io.File
import java.util.Date

/**
 * Writes a privacy-bounded crash snapshot and then delegates to the handler
 * that was active before MyAi installed its handler.
 */
internal class CrashDiagnosticsHandler(
    initialCrashFile: File,
    private val delegate: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {
    @Volatile
    private var crashFile: File = initialCrashFile

    fun updateCrashFile(file: File) {
        crashFile = file
    }

    override fun uncaughtException(thread: Thread, error: Throwable) {
        runCatching {
            crashFile.writeText(buildString {
                appendLine("Captured: ${Date()}")
                appendLine("Thread: ${thread.name}")
                appendLine("Exception: ${error.javaClass.name}")
                appendLine("Stack frames (message omitted):")
                error.stackTrace.take(MAX_STACK_FRAMES).forEach {
                    appendLine("${it.className}.${it.methodName}:${it.lineNumber}")
                }
            })
        }
        delegate?.uncaughtException(thread, error)
    }

    companion object {
        private const val MAX_STACK_FRAMES = 24
    }
}

/**
 * Installs one process-wide handler. Recreated Activities update the destination
 * file instead of wrapping the previous MyAi handler in another handler.
 */
internal object CrashDiagnostics {
    private var installedHandler: CrashDiagnosticsHandler? = null

    @Synchronized
    fun install(crashFile: File) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        val existing = installedHandler

        if (existing != null && current === existing) {
            existing.updateCrashFile(crashFile)
            return
        }

        val replacement = CrashDiagnosticsHandler(crashFile, current)
        installedHandler = replacement
        Thread.setDefaultUncaughtExceptionHandler(replacement)
    }
}
