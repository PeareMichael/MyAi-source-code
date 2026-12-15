package com.myai.app.core.data

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class OrientationStoreTest {
    @Test
    fun loadReturnsFiveEmptyAnswersWhenNothingHasBeenSaved() {
        val preferences = TestPreferences()
        val store = OrientationStore(preferences.sharedPreferences)

        assertEquals(List(5) { "" }, store.loadAnswers())
        assertFalse(store.isSaved())
    }

    @Test
    fun loadRestoresSavedAnswersAndPadsShortOrMalformedDataSafely() {
        val preferences = TestPreferences(
            mapOf(OrientationStore.ORIENTATION_ANSWERS_KEY to """["one","two"]""")
        )

        assertEquals(listOf("one", "two", "", "", ""), OrientationStore(preferences.sharedPreferences).loadAnswers())

        preferences.putRaw(OrientationStore.ORIENTATION_ANSWERS_KEY, """["one",broken""")
        assertEquals(listOf("one", "", "", "", ""), OrientationStore(preferences.sharedPreferences).loadAnswers())
    }

    @Test
    fun saveOriginalAnswersTrimsAndPersistsExactlyFiveAnswers() {
        val preferences = TestPreferences()
        val store = OrientationStore(preferences.sharedPreferences)

        assertTrue(store.saveOriginalAnswers(listOf(" one ", "two", " three ", "four", " five ", "ignored")))

        assertEquals(listOf("one", "two", "three", "four", "five"), store.loadAnswers())
        assertTrue(store.isSaved())
    }

    @Test
    fun completedOrientationCannotBeOverwrittenByAnotherSave() {
        val preferences = TestPreferences()
        val store = OrientationStore(preferences.sharedPreferences)
        store.saveOriginalAnswers(listOf("original 1", "original 2", "original 3", "original 4", "original 5"))

        assertFalse(store.saveOriginalAnswers(listOf("replacement 1", "replacement 2", "replacement 3", "replacement 4", "replacement 5")))
        assertEquals(
            listOf("original 1", "original 2", "original 3", "original 4", "original 5"),
            store.loadAnswers()
        )
    }

    private class TestPreferences(initial: Map<String, Any> = emptyMap()) {
        private val values = initial.toMutableMap()

        fun putRaw(key: String, value: String) {
            values[key] = value
        }

        val sharedPreferences: SharedPreferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method, args ->
            when (method.name) {
                "getString" -> values[args!![0] as String] as? String ?: args.getOrNull(1) as? String
                "getBoolean" -> values[args!![0] as String] as? Boolean ?: args.getOrNull(1) as? Boolean ?: false
                "edit" -> editor()
                "toString" -> "TestPreferences"
                else -> throw UnsupportedOperationException("Unexpected SharedPreferences call: ${method.name}")
            }
        } as SharedPreferences

        private fun editor(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Any>()
            lateinit var proxy: SharedPreferences.Editor
            proxy = Proxy.newProxyInstance(
                SharedPreferences.Editor::class.java.classLoader,
                arrayOf(SharedPreferences.Editor::class.java)
            ) { _, method, args ->
                when (method.name) {
                    "putString", "putBoolean" -> {
                        pending[args!![0] as String] = args[1] as Any
                        proxy
                    }
                    "apply" -> {
                        values.putAll(pending)
                        null
                    }
                    "commit" -> {
                        values.putAll(pending)
                        true
                    }
                    "toString" -> "TestPreferences.Editor"
                    else -> throw UnsupportedOperationException("Unexpected editor call: ${method.name}")
                }
            } as SharedPreferences.Editor
            return proxy
        }
    }
}
