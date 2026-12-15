package com.myai.app.core.diagnostics

import org.json.JSONArray

/**
 * Returns a safe, human-readable memory-store status without exposing record
 * contents or presenting malformed stored data as an empty store.
 */
internal fun memoryRecordCountLabel(serialized: String?): String =
    runCatching {
        "${JSONArray(serialized ?: "[]").length()} local records"
    }.getOrElse {
        "Unavailable — stored data is unreadable"
    }
