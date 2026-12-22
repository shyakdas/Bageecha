package com.bageecha.feature.tips.data

import com.bageecha.core.data.KeyValueStore
import com.bageecha.feature.tips.domain.TipProgress
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.feature.tips.domain.TipsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Tip progress saved on this phone, next to the app settings. */
class StoredTipsRepository(
    private val store: KeyValueStore,
) : TipsRepository {
    private val state = MutableStateFlow(load())
    override val progress: StateFlow<TipProgress> = state.asStateFlow()

    override fun start() = save { it.copy(started = true) }

    override fun markDone(step: TipStep) = save { it.copy(done = it.done + step) }

    override fun finish() = save { it.copy(finished = true) }

    override fun reset() = save { TipProgress(started = true) }

    private fun save(change: (TipProgress) -> TipProgress) {
        val next = state.updateAndGet(change)
        store.putString(KEY_STARTED, next.started.toString())
        store.putString(KEY_FINISHED, next.finished.toString())
        store.putString(KEY_DONE, next.done.joinToString(SEPARATOR) { it.name })
    }

    private fun load(): TipProgress = TipProgress(
        started = store.getString(KEY_STARTED)?.toBooleanStrictOrNull() ?: false,
        finished = store.getString(KEY_FINISHED)?.toBooleanStrictOrNull() ?: false,
        done = store.getString(KEY_DONE).orEmpty()
            .split(SEPARATOR)
            .mapNotNull { name -> TipStep.entries.firstOrNull { it.name == name } }
            .toSet(),
    )

    private companion object {
        const val KEY_STARTED = "tips_started"
        const val KEY_FINISHED = "tips_finished"
        const val KEY_DONE = "tips_done"
        const val SEPARATOR = ","
    }
}
