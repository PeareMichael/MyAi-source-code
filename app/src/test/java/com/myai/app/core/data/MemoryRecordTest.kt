package com.myai.app.core.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRecordTest {
    @Test
    fun knownFieldsRoundTripWithoutChangingTheirValues() {
        val original = JSONObject()
            .put("type", "Experience")
            .put("text", "A day at the coast")
            .put("created", 1734000000000L)

        val restored = MemoryRecord.fromJsonObject(original).toJsonObject()

        assertEquals("Experience", restored.getString("type"))
        assertEquals("A day at the coast", restored.getString("text"))
        assertEquals(1734000000000L, restored.getLong("created"))
    }

    @Test
    fun unknownFieldsSurviveWhenKnownFieldsAreRewritten() {
        val original = JSONObject()
            .put("type", "Fact")
            .put("text", "Original text")
            .put("created", 100L)
            .put("futureField", "keep-me")
            .put("futureFlag", true)

        val updated = MemoryRecord.fromJsonObject(original).copy(
            text = "Updated text"
        ).toJsonObject()

        assertEquals("Updated text", updated.getString("text"))
        assertEquals("keep-me", updated.getString("futureField"))
        assertTrue(updated.getBoolean("futureFlag"))
    }

    @Test
    fun missingKnownFieldsUseSafeDefaults() {
        val restored = MemoryRecord.fromJsonObject(JSONObject())

        assertEquals("", restored.type)
        assertEquals("", restored.text)
        assertEquals(0L, restored.created)
    }
}
