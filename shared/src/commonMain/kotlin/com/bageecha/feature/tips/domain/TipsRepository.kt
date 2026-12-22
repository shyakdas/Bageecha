package com.bageecha.feature.tips.domain

import kotlinx.coroutines.flow.StateFlow

/** First-run tip progress, kept on this phone so each tip shows once. */
interface TipsRepository {
    val progress: StateFlow<TipProgress>

    fun start()

    fun markDone(step: TipStep)

    /** Skip tips: no more tips until "Show tips again". */
    fun finish()

    /** "Show tips again": the guide starts over from the first step. */
    fun reset()
}
