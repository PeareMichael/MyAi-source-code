package com.myai.app.core.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechRatePolicyTest {
    @Test
    fun preservesRatesWithinSupportedRange() {
        assertEquals(0.75f, SpeechRatePolicy.normalize(0.75f), 0.0001f)
        assertEquals(1f, SpeechRatePolicy.normalize(1f), 0.0001f)
        assertEquals(1.8f, SpeechRatePolicy.normalize(1.8f), 0.0001f)
    }

    @Test
    fun clampsRatesToSupportedBounds() {
        assertEquals(SpeechRatePolicy.MIN, SpeechRatePolicy.normalize(0.1f), 0.0001f)
        assertEquals(SpeechRatePolicy.MAX, SpeechRatePolicy.normalize(3f), 0.0001f)
    }

    @Test
    fun replacesNonFiniteRatesWithDefault() {
        assertEquals(SpeechRatePolicy.DEFAULT, SpeechRatePolicy.normalize(Float.NaN), 0.0001f)
        assertEquals(SpeechRatePolicy.DEFAULT, SpeechRatePolicy.normalize(Float.POSITIVE_INFINITY), 0.0001f)
    }
}
