package com.myai.app.core.data

import android.content.SharedPreferences
import org.json.JSONArray

/**
 * SharedPreferences adapter for the existing local memory format.
 *
 * Compatibility contract:
 * - preferences file is supplied by the caller (currently "myai")
 * - key remains "memories"
 * - each JSON record retains type, text and created fields
 */
class MemoryRepository(private val preferences: SharedPreferences) {
    fun load(): List<MemoryRecord> = runCatching {
        val array = JSONArray(preferences.getString(MEMORIES_KEY, EMPTY_ARRAY))
        (0 until array.length()).map { index ->
            MemoryRecord.fromJsonObject(array.getJSONObject(index))
        }
    }.getOrDefault(emptyList())

    fun save(records: List<MemoryRecord>) {
        val array = JSONArray()
        records.forEach { array.put(it.toJsonObject()) }
        preferences.edit().putString(MEMORIES_KEY, array.toString()).apply()
    }

    fun add(record: MemoryRecord) {
        save(load() + record)
    }

    fun deleteAt(records: List<MemoryRecord>, index: Int) {
        if (index !in records.indices) return
        save(records.filterIndexed { recordIndex, _ -> recordIndex != index })
    }

    fun toJson(records: List<MemoryRecord>, indentSpaces: Int = 0): String {
        val array = JSONArray()
        records.forEach { array.put(it.toJsonObject()) }
        return if (indentSpaces > 0) array.toString(indentSpaces) else array.toString()
    }

    companion object {
        const val MEMORIES_KEY = "memories"
        private const val EMPTY_ARRAY = "[]"
    }
}
