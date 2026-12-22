package com.bageecha.platform

import android.util.Log
import com.bageecha.feature.identify.domain.GeminiModels
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a Gemini call and writes why it failed to Logcat under the tag "Bageecha AI", so a setup problem
 * (AI Logic not turned on, App Check refusing the app) can be seen with `adb logcat -s "Bageecha AI"`.
 */
@Suppress("TooGenericExceptionCaught") // Logs any failure, then rethrows it unchanged.
internal suspend fun <T> loggingAiFailure(what: String, block: suspend () -> T): T = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Log.w(AI_LOG_TAG, "$what failed: ${failure.message}", failure)
    throw failure
}

private const val AI_LOG_TAG = "Bageecha AI"

/** Asks Gemini through [GeminiModels] (a retry, then the lighter model when busy) and logs a final failure. */
internal suspend fun <T> askGemini(what: String, ask: suspend (model: String) -> T): T =
    loggingAiFailure(what) { GeminiModels.ask(ask = ask) }
