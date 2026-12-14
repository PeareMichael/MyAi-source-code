package com.myai.app.feature.memory

/**
 * Pure rules shared by the Memory UI and JVM unit tests.
 * Storage compatibility remains owned by the existing SharedPreferences code.
 */
object MemoryRules {
    const val MAX_RECORDS = 250
    const val MAX_NOTE_LENGTH = 4000
    const val MAX_SEARCH_LENGTH = 100
    val categories = listOf("Fact", "Experience", "Imagination")

    fun canSave(note: String, recordCount: Int): Boolean =
        note.isNotBlank() && recordCount < MAX_RECORDS

    fun isValidCategory(category: String): Boolean =
        category in categories

    fun matchesSearch(type: String, text: String, query: String): Boolean =
        query.isBlank() ||
            text.contains(query, ignoreCase = true) ||
            type.contains(query, ignoreCase = true)

    /**
     * Returns storage indices rather than records so identical records remain
     * distinguishable when the UI displays and deletes filtered results.
     */
    fun matchingRecordIndices(records: List<com.myai.app.core.data.MemoryRecord>, query: String): List<Int> =
        records.indices.filter { index ->
            val record = records[index]
            matchesSearch(record.type, record.text, query)
        }
}
