package com.myai.app.core.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechLifecycleStateTest {
    @Test
    fun startsInitialisingAndBecomesReadyAfterSuccessfulInitialisation() {
        val state = SpeechLifecycleState()

        assertEquals(
            SpeechLifecycleState.Snapshot(false, false, "Initialising speech"),
            state.snapshot()
        )

        val transition = state.onInitialised(success = true)
        assertEquals("tts_ready", transition?.event)
        assertEquals(
            SpeechLifecycleState.Snapshot(true, false, "Speech ready"),
            transition?.snapshot
        )
    }

    @Test
    fun startAndCompletionUpdateSpeakingState() {
        val state = SpeechLifecycleState()
        state.onInitialised(success = true)

        val started = state.onStarted()
        assertEquals("speech_started", started?.event)
        assertTrue(started?.snapshot?.speaking == true)

        val completed = state.onCompleted()
        assertEquals("speech_completed", completed?.event)
        assertEquals(
            SpeechLifecycleState.Snapshot(true, false, "Speech ready"),
            completed?.snapshot
        )
    }

    @Test
    fun errorClearsSpeakingAndReportsErrorStatus() {
        val state = SpeechLifecycleState()
        state.onInitialised(success = true)
        state.onStarted()

        val failed = state.onError()
        assertEquals("speech_error", failed?.event)
        assertEquals(
            SpeechLifecycleState.Snapshot(true, false, "Speech error"),
            failed?.snapshot
        )
    }

    @Test
    fun failedInitialisationDoesNotAcceptSpeechCallbacks() {
        val state = SpeechLifecycleState()
        val failed = state.onInitialised(success = false)

        assertEquals("tts_initialisation_failed", failed?.event)
        assertFalse(failed?.snapshot?.ready == true)
        assertNull(state.onStarted())
        assertNull(state.onCompleted())
        assertNull(state.onError())
    }

    @Test
    fun shutdownResetsStateAndIgnoresLateCallbacks() {
        val state = SpeechLifecycleState()
        state.onInitialised(success = true)
        state.onStarted()

        assertEquals(
            SpeechLifecycleState.Snapshot(false, false, "Speech unavailable"),
            state.onShutdown()
        )
        assertNull(state.onInitialised(success = true))
        assertNull(state.onStarted())
        assertNull(state.onCompleted())
        assertNull(state.onError())
    }
}
