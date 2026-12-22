package com.bageecha.feature.tips.domain

/** The rules of the first-run guide: when it starts, which step is next and when a step is done. */
object TipGuide {
    /** The step to show now, or null when the guide hasn't started, was skipped or is complete. */
    fun currentStep(progress: TipProgress): TipStep? {
        if (!progress.started || progress.finished) return null
        return TipStep.entries.firstOrNull { it !in progress.done }
    }

    /** The guide starts once, for a signed-in person whose garden has no plants yet. */
    fun shouldStart(progress: TipProgress, counts: GardenCounts): Boolean =
        !progress.started && !progress.finished && counts.plants == 0

    /** The steps the person did themselves between two readings of the garden. */
    fun stepsDoneBetween(before: GardenCounts, after: GardenCounts): Set<TipStep> = buildSet {
        if (after.plants > before.plants) add(TipStep.AddPlant)
        if (after.reminders > before.reminders) add(TipStep.Reminder)
        if (after.doneToday > before.doneToday) add(TipStep.TodayList)
    }

    /** True when the garden already shows this step done, as after "Show tips again". */
    fun isAlreadyDone(step: TipStep, counts: GardenCounts): Boolean = when (step) {
        TipStep.AddPlant -> counts.plants > 0
        TipStep.Reminder -> counts.reminders > 0
        TipStep.TodayList -> counts.doneToday > 0
        TipStep.HealthCheck -> false
    }

    /** The step that is done as soon as the person opens [target], if any. */
    fun stepDoneByOpening(target: TipId): TipStep? = if (target == TipId.HealthCheck) TipStep.HealthCheck else null

    fun buttonFor(target: TipId, stepAlreadyDone: Boolean): TipButton = when {
        stepAlreadyDone -> TipButton.Next
        target.opensSomething -> TipButton.ShowMe
        else -> TipButton.GotIt
    }
}
