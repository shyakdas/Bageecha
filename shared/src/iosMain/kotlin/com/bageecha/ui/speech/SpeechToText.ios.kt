package com.bageecha.ui.speech

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bageecha.platform.SpeechBridge
import org.koin.compose.koinInject

@Composable
actual fun rememberSpeechToText(): SpeechToText? {
    val bridge = koinInject<SpeechBridge>()
    return remember(bridge) { BridgeSpeechToText(bridge) }
}

/** Apple's Speech framework, through the Swift [SpeechBridge]. */
private class BridgeSpeechToText(
    private val bridge: SpeechBridge,
) : SpeechToText {
    override fun canListen(languageTag: String): Boolean = bridge.isAvailable(languageTag)

    override fun start(languageTag: String, onWords: (String) -> Unit, onDone: (String?, SpeechProblem?) -> Unit) {
        bridge.listen(languageTag, onWords) { words, problem ->
            val heard = words?.takeIf { it.isNotBlank() }
            onDone(heard, if (heard == null) problemOf(problem) else null)
        }
    }

    override fun stop() = bridge.stop()

    /** The Swift bridge's problem code: "denied", "unavailable" or "other"; none when cancelled. */
    private fun problemOf(code: String?): SpeechProblem? = when (code) {
        null -> null
        "denied" -> SpeechProblem.NoPermission
        "unavailable" -> SpeechProblem.LanguageMissing
        else -> SpeechProblem.Other
    }
}
