package com.myai.app.core.speech

/** Bounds the user-configurable Android text-to-speech rate. */
internal object SpeechRatePolicy {
    const val DEFAULT = 1f
    const val MIN = 0.5f
    const val MAX = 2f

    fun normalize(rate: Float): Float =
        if (rate.isFinite()) rate.coerceIn(MIN, MAX) else DEFAULT
}
