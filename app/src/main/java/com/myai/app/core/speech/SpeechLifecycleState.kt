package com.myai.app.core.speech

/**
 * Thread-safe, Android-independent state machine for the TextToSpeech lifecycle.
 * Late callbacks after shutdown are ignored.
 */
internal class SpeechLifecycleState {
    data class Snapshot(
        val ready: Boolean,
        val speaking: Boolean,
        val status: String
    )

    data class Transition(
        val event: String,
        val snapshot: Snapshot
    )

    private var ready = false
    private var speaking = false
    private var closed = false
    private var status = "Initialising speech"

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(ready, speaking, status)

    @Synchronized
    fun onInitialised(success: Boolean): Transition? {
        if (closed) return null
        ready = success
        speaking = false
        status = if (ready) "Speech ready" else "Speech unavailable"
        return transition(if (ready) "tts_ready" else "tts_initialisation_failed")
    }

    @Synchronized
    fun onStarted(): Transition? {
        if (closed || !ready) return null
        speaking = true
        return transition("speech_started")
    }

    @Synchronized
    fun onCompleted(): Transition? {
        if (closed || !ready) return null
        speaking = false
        status = "Speech ready"
        return transition("speech_completed")
    }

    @Synchronized
    fun onError(): Transition? {
        if (closed || !ready) return null
        speaking = false
        status = "Speech error"
        return transition("speech_error")
    }

    @Synchronized
    fun onShutdown(): Snapshot {
        closed = true
        ready = false
        speaking = false
        status = "Speech unavailable"
        return snapshot()
    }

    private fun transition(event: String) = Transition(event, snapshot())
}
