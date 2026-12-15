package com.myai.app.core.data

import android.content.SharedPreferences
import org.json.JSONArray

/**
 * Owns the existing orientation answer keys and their first-save behaviour.
 * Original answers are retained once orientation has been completed.
 */
class OrientationStore(private val preferences: SharedPreferences) {
    fun isSaved(): Boolean = preferences.getBoolean(ORIENTATION_SAVED_KEY, false)

    fun loadAnswers(): List<String> {
        val answers = mutableListOf<String>()
        val stored = preferences.getString(ORIENTATION_ANSWERS_KEY, null)
        if (stored != null) {
            runCatching {
                val array = JSONArray(stored)
                for (index in 0 until array.length().coerceAtMost(QUESTION_COUNT)) {
                    answers.add(array.optString(index))
                }
            }
        }
        while (answers.size < QUESTION_COUNT) answers.add("")
        return answers
    }

    /**
     * Saves the five original answers once. Returns false if already saved.
     */
    fun saveOriginalAnswers(answers: List<String>): Boolean {
        if (isSaved()) return false
        val json = JSONArray()
        repeat(QUESTION_COUNT) { index ->
            json.put(answers.getOrNull(index).orEmpty().trim())
        }
        preferences.edit()
            .putString(ORIENTATION_ANSWERS_KEY, json.toString())
            .putBoolean(ORIENTATION_SAVED_KEY, true)
            .apply()
        return true
    }

    companion object {
        const val ORIENTATION_ANSWERS_KEY = "orientation_answers"
        const val ORIENTATION_SAVED_KEY = "orientation_saved"
        const val QUESTION_COUNT = 5
    }
}
