package com.myai.app.core.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeechRequestPolicyTest {
    @Test
    fun requestIsRejectedWhenEngineIsNotReady() {
        assertNull(SpeechRequestPolicy.prepare("Hello", engineReady = false))
    }

    @Test
    fun blankSpeechRequestIsRejected() {
        assertNull(SpeechRequestPolicy.prepare("  \n ", engineReady = true))
    }

    @Test
    fun validRequestIsPreserved() {
        assertEquals("Hello, MyAi.", SpeechRequestPolicy.prepare("Hello, MyAi.", engineReady = true))
    }

    @Test
    fun speechRequestIsBoundedToThreeThousandCharacters() {
        assertEquals(
            SpeechRequestPolicy.MAX_TEXT_LENGTH,
            SpeechRequestPolicy.prepare("x".repeat(4000), engineReady = true)?.length
        )
    }
}
