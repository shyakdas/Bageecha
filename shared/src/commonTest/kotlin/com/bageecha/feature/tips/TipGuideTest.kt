package com.bageecha.feature.tips

import com.bageecha.feature.tips.domain.GardenCounts
import com.bageecha.feature.tips.domain.TipButton
import com.bageecha.feature.tips.domain.TipGuide
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipProgress
import com.bageecha.feature.tips.domain.TipStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TipGuideTest {
    private val empty = GardenCounts(plants = 0, reminders = 0, doneToday = 0)

    @Test
    fun noTipBeforeTheGuideStarts() {
        assertNull(TipGuide.currentStep(TipProgress()))
    }

    @Test
    fun stepsComeInOrder() {
        assertEquals(TipStep.AddPlant, TipGuide.currentStep(TipProgress(started = true)))
        assertEquals(
            TipStep.Reminder,
            TipGuide.currentStep(TipProgress(started = true, done = setOf(TipStep.AddPlant))),
        )
        assertEquals(
            TipStep.TodayList,
            TipGuide.currentStep(TipProgress(started = true, done = setOf(TipStep.AddPlant, TipStep.Reminder))),
        )
    }

    @Test
    fun aStepDoneEarlyIsPassedOver() {
        val progress = TipProgress(started = true, done = setOf(TipStep.Reminder))
        assertEquals(TipStep.AddPlant, TipGuide.currentStep(progress))
        assertEquals(TipStep.TodayList, TipGuide.currentStep(progress.copy(done = progress.done + TipStep.AddPlant)))
    }

    @Test
    fun skippingOrFinishingEveryStepEndsTheGuide() {
        assertNull(TipGuide.currentStep(TipProgress(started = true, finished = true)))
        assertNull(TipGuide.currentStep(TipProgress(started = true, done = TipStep.entries.toSet())))
    }

    @Test
    fun startsOnlyForAnEmptyGardenAndOnlyOnce() {
        assertTrue(TipGuide.shouldStart(TipProgress(), empty))
        assertFalse(TipGuide.shouldStart(TipProgress(), empty.copy(plants = 3)))
        assertFalse(TipGuide.shouldStart(TipProgress(started = true), empty))
        assertFalse(TipGuide.shouldStart(TipProgress(finished = true), empty))
    }

    @Test
    fun countsGoingUpMarkTheirSteps() {
        assertEquals(setOf(TipStep.AddPlant), TipGuide.stepsDoneBetween(empty, empty.copy(plants = 1)))
        assertEquals(
            setOf(TipStep.Reminder, TipStep.TodayList),
            TipGuide.stepsDoneBetween(empty.copy(plants = 2), empty.copy(plants = 2, reminders = 1, doneToday = 1)),
        )
        // Deleting a plant or taking back a job is not doing a step.
        assertEquals(emptySet<TipStep>(), TipGuide.stepsDoneBetween(empty.copy(plants = 2, doneToday = 1), empty))
    }

    @Test
    fun theButtonFitsTheTarget() {
        assertEquals(TipButton.ShowMe, TipGuide.buttonFor(TipId.AddPlant, stepAlreadyDone = false))
        assertEquals(TipButton.ShowMe, TipGuide.buttonFor(TipId.TabReminders, stepAlreadyDone = false))
        assertEquals(TipButton.GotIt, TipGuide.buttonFor(TipId.TodayList, stepAlreadyDone = false))
        assertEquals(TipButton.Next, TipGuide.buttonFor(TipId.AddPlant, stepAlreadyDone = true))
    }

    @Test
    fun onlyTheHealthCheckIsDoneByOpeningIt() {
        assertEquals(TipStep.HealthCheck, TipGuide.stepDoneByOpening(TipId.HealthCheck))
        assertNull(TipGuide.stepDoneByOpening(TipId.AddPlant))
    }
}
