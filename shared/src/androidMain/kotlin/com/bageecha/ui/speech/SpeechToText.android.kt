package com.bageecha.ui.speech

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberSpeechToText(): SpeechToText? {
    val context = LocalContext.current
    val input = remember { SystemSpeechInput() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val words = heardWords(result)
        input.finish(words, if (words == null) problemOf(result.resultCode) else null)
    }
    SideEffect { input.launcher = launcher }
    val available = remember(context) { speechIntent(DEFAULT_LANGUAGE).resolveActivity(context.packageManager) != null }
    return input.takeIf { available }
}

/**
 * Android's own speech recognizer screen (RecognizerIntent), which asks for the microphone itself,
 * so the app needs no microphone permission. It shows what it hears, then hands back the words.
 */
private class SystemSpeechInput : SpeechToText {
    var launcher: ActivityResultLauncher<Intent>? = null
    private var pending: ((String?, SpeechProblem?) -> Unit)? = null

    // Google's recognizer offers all the app's languages; one that isn't set up says so when it opens.
    override fun canListen(languageTag: String): Boolean = true

    override fun start(languageTag: String, onWords: (String) -> Unit, onDone: (String?, SpeechProblem?) -> Unit) {
        pending = onDone
        val open = launcher ?: return finish(null, SpeechProblem.Other)
        runCatching { open.launch(speechIntent(languageTag)) }.onFailure { finish(null, SpeechProblem.Other) }
    }

    // The recognizer screen has its own stop; once it's gone, nothing more will come.
    override fun stop() = finish(null, null)

    fun finish(words: String?, problem: SpeechProblem?) {
        val callback = pending
        pending = null
        callback?.invoke(words, problem)
    }
}

private const val DEFAULT_LANGUAGE = "en"

/**
 * Free-form speech in [languageTag] as spoken in India (bn-IN, hi-IN …). The language is set as the
 * preference too: some versions of Google's recognizer read only that one, and fell back to English.
 */
private fun speechIntent(languageTag: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    val locale = "$languageTag-IN"
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
}

/** What went wrong, from the recognizer screen's result code; a plain cancel is no problem. */
private fun problemOf(resultCode: Int): SpeechProblem? = when (resultCode) {
    Activity.RESULT_OK, Activity.RESULT_CANCELED -> null
    RecognizerIntent.RESULT_NO_MATCH -> SpeechProblem.NotHeard
    RecognizerIntent.RESULT_AUDIO_ERROR -> SpeechProblem.NoPermission
    else -> SpeechProblem.Other
}

private fun heardWords(result: ActivityResult): String? = result.data
    ?.takeIf { result.resultCode == Activity.RESULT_OK }
    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
    ?.firstOrNull()
    ?.takeIf { it.isNotBlank() }
