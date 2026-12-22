package com.bageecha.feature.identify.domain

import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/**
 * Which Gemini model answers, and what happens when Google's free tier is busy. A busy answer
 * ("overloaded", "try again later", a quota limit) is tried once more after a short wait, then on a
 * lighter model that has its own free quota. Any other failure is passed on at once.
 */
object GeminiModels {
    /** Gemini Developer API model on Firebase's no-cost tier. */
    const val PRIMARY = "gemini-3.8-flash"

    /** Lighter stable model, used when [PRIMARY] is busy. */
    const val FALLBACK = "gemini-3.5-flash-lite"

    private const val RETRY_WAIT_MILLIS = 1_500L

    private val busyWords = listOf("overloaded", "try again later", "unavailable", "503", "429", "quota", "busy")

    /** True when a failure says the service is busy rather than that the request was wrong. */
    fun isBusy(failure: Throwable): Boolean {
        val text = generateSequence(failure) { it.cause }.mapNotNull { it.message?.lowercase() }.joinToString(" ")
        return busyWords.any { it in text }
    }

    /** Runs [ask] with [PRIMARY], again after a wait if it was busy, then with [FALLBACK]. */
    suspend fun <T> ask(
        waitMillis: Long = RETRY_WAIT_MILLIS,
        ask: suspend (model: String) -> T,
    ): T {
        val attempts = listOf(PRIMARY to 0L, PRIMARY to waitMillis, FALLBACK to 0L)
        var lastBusy: Throwable? = null
        for ((model, wait) in attempts) {
            if (wait > 0) delay(wait)
            val result = runCatching { ask(model) }
            val failure = result.exceptionOrNull() ?: return result.getOrThrow()
            if (failure is CancellationException || !isBusy(failure)) throw failure
            lastBusy = failure
        }
        throw checkNotNull(lastBusy)
    }
}
