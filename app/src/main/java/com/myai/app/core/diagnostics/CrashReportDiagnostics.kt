package com.myai.app.core.diagnostics

import java.io.File

/**
 * Reads only the bounded crash summary for an explicit diagnostics export.
 * A missing or unreadable crash file must not prevent the rest of the report.
 */
internal fun crashReportLabel(crashFile: File, maxChars: Int = 8_192): String {
    if (!crashFile.exists()) return "No recorded uncaught crash"
    return runCatching {
        crashFile.readText().take(maxChars.coerceAtLeast(0))
    }.getOrElse {
        "Unavailable — crash report could not be read"
    }
}
