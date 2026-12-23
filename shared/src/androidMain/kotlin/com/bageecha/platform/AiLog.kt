package com.bageecha.platform

import android.util.Log
import com.bageecha.feature.identify.domain.GeminiModels
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource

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

/**
 * Asks Gemini through [GeminiModels] ([first], a retry, then the other model when busy) and logs a final failure.
 * Each try is timed in Logcat, such as "Plant name took 2140 ms on gemini-3.8-flash".
 */
internal suspend fun <T> askGemini(
    what: String,
    first: String = GeminiModels.PRIMARY,
    ask: suspend (model: String) -> T,
): T =
    loggingAiFailure(what) {
        GeminiModels.ask(first = first) { model ->
            val started = TimeSource.Monotonic.markNow()
            val outcome = runCatching { ask(model) }
            val millis = started.elapsedNow().inWholeMilliseconds
            val ended = if (outcome.isSuccess) "took" else "failed after"
            Log.i(AI_LOG_TAG, "$what $ended $millis ms on $model")
            outcome.getOrThrow()
        }
    }

/**
 * Streams a Gemini answer through [GeminiModels.stream] and logs a final failure. Each try is timed in
 * Logcat: when its first words came, and how long the whole answer took.
 */
internal fun streamGemini(
    what: String,
    first: String = GeminiModels.PRIMARY,
    ask: (model: String) -> Flow<String>,
): Flow<String> =
    GeminiModels.stream(first = first) { model -> ask(model).timed(what, model) }
        .catch { failure ->
            if (failure !is CancellationException) Log.w(AI_LOG_TAG, "$what failed: ${failure.message}", failure)
            throw failure
        }

private fun Flow<String>.timed(what: String, model: String): Flow<String> {
    var started = TimeSource.Monotonic.markNow()
    var first = true
    return onStart { started = TimeSource.Monotonic.markNow() }
        .onEach {
            if (first) {
                first = false
                Log.i(AI_LOG_TAG, "$what first words after ${started.elapsedNow().inWholeMilliseconds} ms on $model")
            }
        }
        .onCompletion { failure ->
            val ended = if (failure == null) "took" else "failed after"
            Log.i(AI_LOG_TAG, "$what $ended ${started.elapsedNow().inWholeMilliseconds} ms on $model")
        }
}
