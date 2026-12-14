package com.myai.app.core.data

import org.json.JSONObject

/**
 * A local memory record. Original JSON fields are retained when records are rewritten,
 * so a future app version does not discard fields it does not yet understand.
 */
data class MemoryRecord(
    val type: String,
    val text: String,
    val created: Long,
    private val originalFields: JSONObject = JSONObject()
) {
    fun toJsonObject(): JSONObject =
        JSONObject(originalFields.toString())
            .put("type", type)
            .put("text", text)
            .put("created", created)

    companion object {
        fun fromJsonObject(json: JSONObject): MemoryRecord = MemoryRecord(
            type = json.optString("type"),
            text = json.optString("text"),
            created = json.optLong("created"),
            originalFields = JSONObject(json.toString())
        )
    }
}
