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
        input.finish(heardWords(result))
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
    private var pending: ((String?) -> Unit)? = null

    override fun canListen(languageTag: String): Boolean = true

    override fun start(languageTag: String, onWords: (String) -> Unit, onDone: (String?) -> Unit) {
        pending = onDone
        val open = launcher ?: return finish(null)
        runCatching { open.launch(speechIntent(languageTag)) }.onFailure { finish(null) }
    }

    // The recognizer screen has its own stop; once it's gone, nothing more will come.
    override fun stop() = finish(null)

    fun finish(words: String?) {
        val callback = pending
        pending = null
        callback?.invoke(words)
    }
}

private const val DEFAULT_LANGUAGE = "en"

/** Free-form speech in the app language, as spoken in India. */
private fun speechIntent(languageTag: String) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "$languageTag-IN")
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
}

private fun heardWords(result: ActivityResult): String? = result.data
    ?.takeIf { result.resultCode == Activity.RESULT_OK }
    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
    ?.firstOrNull()
    ?.takeIf { it.isNotBlank() }
