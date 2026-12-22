package com.bageecha.ui.speech

import androidx.compose.runtime.Composable

/** The phone's own speech to text: Android's speech recognizer, or Apple's Speech framework on iOS. */
interface SpeechToText {
    /** Whether the phone can turn speech in [languageTag] (BCP 47, such as "hi") into text. */
    fun canListen(languageTag: String): Boolean

    /**
     * Listens once. [onWords] gets the words heard so far where the phone shows them as the person
     * speaks; [onDone] gets the final words, or null when nothing was heard, the person cancelled or
     * the phone refused (no permission).
     */
    fun start(languageTag: String, onWords: (String) -> Unit, onDone: (String?) -> Unit)

    /** Stops listening early; [start]'s onDone is called before this returns. */
    fun stop()
}

/** Remembers the phone's speech to text, or null when it has none. */
@Composable
expect fun rememberSpeechToText(): SpeechToText?
