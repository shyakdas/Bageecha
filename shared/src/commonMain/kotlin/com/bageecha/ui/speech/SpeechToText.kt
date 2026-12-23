package com.bageecha.ui.speech

import androidx.compose.runtime.Composable

/** The phone's own speech to text: Android's speech recognizer, or Apple's Speech framework on iOS. */
interface SpeechToText {
    /** Whether the phone can turn speech in [languageTag] (BCP 47, such as "hi") into text. */
    fun canListen(languageTag: String): Boolean

    /**
     * Listens once for speech in [languageTag]. [onWords] gets the words heard so far where the phone
     * shows them as the person speaks; [onDone] gets the final words, or null with the [SpeechProblem]
     * when it didn't work (null too when the person just cancelled).
     */
    fun start(languageTag: String, onWords: (String) -> Unit, onDone: (String?, SpeechProblem?) -> Unit)

    /** Stops listening early; [start]'s onDone is called before this returns. */
    fun stop()
}

/** Why speaking a question didn't work, so the chat can say what to do. */
enum class SpeechProblem {
    /** The microphone or speech recognition isn't allowed. */
    NoPermission,

    /** The phone can't turn speech in that language into text (not installed or not offered). */
    LanguageMissing,

    /** It listened but caught no words. */
    NotHeard,

    /** Anything else, such as no internet for the phone's recognizer. */
    Other,
}

/** Remembers the phone's speech to text, or null when it has none. */
@Composable
expect fun rememberSpeechToText(): SpeechToText?
