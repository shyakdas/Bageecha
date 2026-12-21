package com.bageecha.core.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** A screen's data on its way: loading, ready, or failed with the reason. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>

    data class Ready<T>(val value: T) : Load<T>

    data class Failed(val error: Throwable) : Load<Nothing>
}

val <T> Load<T>.valueOrNull: T? get() = (this as? Load.Ready<T>)?.value

/** Starts as [Load.Loading], then wraps each value, and turns an error into [Load.Failed]. */
fun <T> Flow<T>.asLoad(): Flow<Load<T>> = map<T, Load<T>> { Load.Ready(it) }
    .onStart { emit(Load.Loading) }
    .catch { emit(Load.Failed(it)) }

/** Restarts a screen's data when the person taps Try again. */
class Retry {
    private val attempts = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> observe(source: () -> Flow<T>): Flow<Load<T>> = attempts.flatMapLatest { source().asLoad() }

    fun restart() = attempts.update { it + 1 }
}
