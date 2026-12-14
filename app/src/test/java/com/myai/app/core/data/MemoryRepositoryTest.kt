package com.myai.app.core.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class MemoryRepositoryTest {
    @Test
    fun loadReadsExistingRecordsFromTheEstablishedKey() {
        val preferences = InMemoryPreferences(
            """[{"type":"Fact","text":"Keep this","created":10,"future":"preserved"}]"""
        )

        val records = MemoryRepository(preferences.sharedPreferences).load()

        assertEquals(1, records.size)
        assertEquals("Fact", records[0].type)
        assertEquals("Keep this", records[0].text)
        assertEquals("preserved", records[0].toJsonObject().getString("future"))
        assertEquals("memories", preferences.lastReadKey)
    }

    @Test
    fun loadRejectsMalformedJsonInsteadOfTreatingItAsAnEmptyStore() {
        val preferences = InMemoryPreferences("""[{"type":"Fact","text":""")

        try {
            MemoryRepository(preferences.sharedPreferences).load()
            throw AssertionError("Expected malformed stored data to be rejected")
        } catch (_: MemoryDataCorruptionException) {
            assertEquals("""[{"type":"Fact","text":""", preferences.value)
        }
    }

    @Test
    fun addDoesNotOverwriteMalformedStoredData() {
        val malformed = """[{"type":"Fact","text":"""
        val preferences = InMemoryPreferences(malformed)

        try {
            MemoryRepository(preferences.sharedPreferences).add(MemoryRecord("Fact", "New", 2L))
            throw AssertionError("Expected add to reject malformed stored data")
        } catch (_: MemoryDataCorruptionException) {
            assertEquals(malformed, preferences.value)
        }
    }

    @Test
    fun addAppendsWithoutDiscardingExistingUnknownFields() {
        val preferences = InMemoryPreferences(
            """[{"type":"Experience","text":"First","created":1,"future":"keep"}]"""
        )
        val repository = MemoryRepository(preferences.sharedPreferences)

        repository.add(MemoryRecord("Fact", "Second", 2L))

        val saved = JSONArray(preferences.value)
        assertEquals(2, saved.length())
        assertEquals("First", saved.getJSONObject(0).getString("text"))
        assertEquals("keep", saved.getJSONObject(0).getString("future"))
        assertEquals("Second", saved.getJSONObject(1).getString("text"))
        assertEquals("memories", preferences.lastWrittenKey)
    }

    @Test
    fun deleteAtRemovesOnlyTheSelectedRecord() {
        val preferences = InMemoryPreferences()
        val repository = MemoryRepository(preferences.sharedPreferences)
        val records = listOf(
            MemoryRecord("Fact", "First", 1L),
            MemoryRecord("Experience", "Second", 2L),
            MemoryRecord("Imagination", "Third", 3L)
        )

        repository.save(records)
        repository.deleteAt(records, 1)

        val saved = JSONArray(preferences.value)
        assertEquals(2, saved.length())
        assertEquals("First", saved.getJSONObject(0).getString("text"))
        assertEquals("Third", saved.getJSONObject(1).getString("text"))
    }

    @Test
    fun deleteAtWithInvalidIndexLeavesStoredDataUnchanged() {
        val preferences = InMemoryPreferences()
        val repository = MemoryRepository(preferences.sharedPreferences)
        val records = listOf(MemoryRecord("Fact", "Keep", 1L))
        repository.save(records)
        val before = preferences.value

        repository.deleteAt(records, 5)

        assertEquals(before, preferences.value)
    }

    @Test
    fun exportContainsAllRecordsAndSupportsIndentedJson() {
        val repository = MemoryRepository(InMemoryPreferences().sharedPreferences)
        val records = listOf(
            MemoryRecord("Fact", "One", 1L),
            MemoryRecord("Imagination", "Two", 2L)
        )

        val compact = repository.toJson(records)
        val indented = repository.toJson(records, indentSpaces = 2)

        assertEquals(2, JSONArray(compact).length())
        assertTrue(indented.contains("\n"))
        assertEquals("Two", JSONArray(indented).getJSONObject(1).getString("text"))
    }

    private class InMemoryPreferences(initialValue: String = "[]") {
        var value: String = initialValue
            private set
        var lastReadKey: String? = null
            private set
        var lastWrittenKey: String? = null
            private set

        val sharedPreferences: SharedPreferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, args ->
            when (method.name) {
                "getString" -> {
                    lastReadKey = args?.get(0) as String
                    value
                }
                "edit" -> editorProxy()
                "toString" -> "InMemoryPreferences"
                else -> throw UnsupportedOperationException("Unexpected SharedPreferences call: ${method.name}")
            }
        } as SharedPreferences

        private fun editorProxy(): SharedPreferences.Editor {
            var pendingValue: String? = null
            lateinit var proxy: SharedPreferences.Editor
            proxy = Proxy.newProxyInstance(
                SharedPreferences.Editor::class.java.classLoader,
                arrayOf(SharedPreferences.Editor::class.java)
            ) { _, method, args ->
                when (method.name) {
                    "putString" -> {
                        lastWrittenKey = args?.get(0) as String
                        pendingValue = args[1] as String
                        proxy
                    }
                    "apply" -> {
                        value = pendingValue ?: value
                        null
                    }
                    "commit" -> {
                        value = pendingValue ?: value
                        true
                    }
                    "toString" -> "InMemoryPreferences.Editor"
                    else -> throw UnsupportedOperationException("Unexpected SharedPreferences.Editor call: ${method.name}")
                }
            } as SharedPreferences.Editor
            return proxy
        }
    }
}
