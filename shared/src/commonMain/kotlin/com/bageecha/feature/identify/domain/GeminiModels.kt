package com.bageecha.feature.identify.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlin.coroutines.cancellation.CancellationException

/**
 * Which Gemini model answers, and what happens when Google's free tier is busy. A busy answer
 * ("overloaded", "try again later", a quota limit) is tried once more after a short wait, then on a
 * lighter model that has its own free quota. Any other failure is passed on at once. The main model
 * thinks at its LOW level ([usesLowThinking]), which answers these short questions much sooner.
 */
object GeminiModels {
    /** Gemini Developer API model on Firebase's no-cost tier. */
    const val PRIMARY = "gemini-3.8-flash"

    /** Lighter stable model, used when [PRIMARY] is busy. */
    const val FALLBACK = "gemini-3.5-flash-lite"

    private const val RETRY_WAIT_MILLIS = 800L

    private val busyWords = listOf("overloaded", "try again later", "unavailable", "503", "429", "quota", "busy")

    /**
     * Whether [model] is asked to think at its LOW level. Only [PRIMARY] is: it thinks at MEDIUM unless
     * told otherwise and can't turn thinking off, while the lighter [FALLBACK] may refuse the setting.
     */
    fun usesLowThinking(model: String): Boolean = model == PRIMARY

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
        var lastBusy: Throwable? = null
        for ((model, wait) in attempts(waitMillis)) {
            if (wait > 0) delay(wait)
            val result = runCatching { ask(model) }
            val failure = result.exceptionOrNull() ?: return result.getOrThrow()
            if (failure is CancellationException || !isBusy(failure)) throw failure
            lastBusy = failure
        }
        throw checkNotNull(lastBusy)
    }

    /**
     * Streams an answer from [ask], trying again like [ask] does when the model is busy, but only
     * while nothing has arrived yet: once the first piece is out, a failure ends the stream.
     */
    fun <T> stream(
        waitMillis: Long = RETRY_WAIT_MILLIS,
        ask: (model: String) -> Flow<T>,
    ): Flow<T> = flow {
        var lastBusy: Throwable? = null
        for ((model, wait) in attempts(waitMillis)) {
            if (wait > 0) delay(wait)
            var started = false
            var failure: Throwable? = null
            ask(model)
                .catch { failure = it }
                .collect {
                    started = true
                    emit(it)
                }
            val failed = failure ?: return@flow
            if (failed is CancellationException || started || !isBusy(failed)) throw failed
            lastBusy = failed
        }
        throw checkNotNull(lastBusy)
    }

    private fun attempts(waitMillis: Long) = listOf(PRIMARY to 0L, PRIMARY to waitMillis, FALLBACK to 0L)
}
