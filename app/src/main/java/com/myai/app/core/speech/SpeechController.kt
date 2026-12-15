package com.myai.app.core.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/**
 * Owns the Android TextToSpeech engine and exposes UI-safe state to the activity.
 */
class SpeechController(
    context: Context,
    private val onEvent: (String) -> Unit
) {
    private var textToSpeech: TextToSpeech? = null
    @Volatile
    private var ready = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val speakingState = mutableStateOf(false)
    private val statusState = mutableStateOf("Initialising speech")

    val isSpeaking: State<Boolean> = speakingState
    val status: State<String> = statusState
    val isReady: Boolean
        get() = ready

    init {
        textToSpeech = TextToSpeech(context) { result ->
            ready = result == TextToSpeech.SUCCESS
            statusState.value = if (ready) "Speech ready" else "Speech unavailable"
            onEvent(if (ready) "tts_ready" else "tts_initialisation_failed")

            if (ready) {
                textToSpeech?.language = Locale.getDefault()
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {
                        onEvent("speech_started")
                        mainHandler.post { speakingState.value = true }
                    }

                    override fun onDone(id: String?) {
                        onEvent("speech_completed")
                        mainHandler.post {
                            speakingState.value = false
                            statusState.value = "Speech ready"
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        onEvent("speech_error")
                        mainHandler.post {
                            speakingState.value = false
                            statusState.value = "Speech error"
                        }
                    }
                })
            }
        }
    }

    fun speak(text: String) {
        val safeText = SpeechRequestPolicy.prepare(text, ready)
        if (safeText == null) {
            statusState.value = if (ready) "Enter text to speak" else "Speech engine is not ready"
            onEvent("speech_blocked")
            return
        }

        onEvent("speech_requested")
        textToSpeech?.speak(
            safeText,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "myai-${System.currentTimeMillis()}"
        )
    }

    fun shutdown() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        ready = false
    }
}
