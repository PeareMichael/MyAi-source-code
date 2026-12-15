package com.myai.app.core.speech

/**
 * Keeps speech request validation deterministic and independent of Android TTS.
 */
internal object SpeechRequestPolicy {
    const val MAX_TEXT_LENGTH = 3000

    fun prepare(text: String, engineReady: Boolean): String? =
        if (!engineReady || text.isBlank()) null else text.take(MAX_TEXT_LENGTH)
}
