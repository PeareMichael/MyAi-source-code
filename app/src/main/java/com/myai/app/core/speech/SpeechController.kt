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
    private val lifecycle = SpeechLifecycleState()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRate = context.getSharedPreferences("myai", Context.MODE_PRIVATE)
        .getFloat("speech_rate", 1f).coerceIn(0.5f, 2f)
    private val speakingState = mutableStateOf(false)
    private val statusState = mutableStateOf("Initialising speech")

    val isSpeaking: State<Boolean> = speakingState
    val status: State<String> = statusState
    val isReady: Boolean
        get() = lifecycle.snapshot().ready

    init {
        textToSpeech = TextToSpeech(context) { result ->
            val transition = lifecycle.onInitialised(result == TextToSpeech.SUCCESS)
                ?: return@TextToSpeech
            publish(transition)

            if (transition.snapshot.ready) {
                textToSpeech?.language = Locale.getDefault()
                textToSpeech?.setSpeechRate(speechRate)
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {
                        lifecycle.onStarted()?.let(::publish)
                    }

                    override fun onDone(id: String?) {
                        lifecycle.onCompleted()?.let(::publish)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        lifecycle.onError()?.let(::publish)
                    }
                })
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 2f)
        textToSpeech?.setSpeechRate(speechRate)
        // Preference storage keeps the setting stable across app restarts.
        // The engine's context is application-scoped; reuse the controller's initial preference store.
    }

    fun speak(text: String) {
        val ready = lifecycle.snapshot().ready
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
        val engine = textToSpeech
        textToSpeech = null
        val snapshot = lifecycle.onShutdown()
        engine?.stop()
        engine?.shutdown()
        mainHandler.post {
            speakingState.value = snapshot.speaking
            statusState.value = snapshot.status
        }
    }

    private fun publish(transition: SpeechLifecycleState.Transition) {
        onEvent(transition.event)
        mainHandler.post {
            speakingState.value = transition.snapshot.speaking
            statusState.value = transition.snapshot.status
        }
    }
}
