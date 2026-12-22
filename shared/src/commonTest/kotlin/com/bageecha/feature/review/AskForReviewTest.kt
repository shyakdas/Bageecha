package com.bageecha.feature.review

import com.bageecha.core.config.FeatureFlag
import com.bageecha.core.config.RemoteNumber
import com.bageecha.feature.review.data.StoredReviewHistoryRepository
import com.bageecha.feature.review.domain.AskForReviewUseCase
import com.bageecha.feature.review.domain.ReviewHistory
import com.bageecha.feature.review.domain.ReviewPromptPolicy
import com.bageecha.testing.FakeFeatureFlags
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class AskForReviewTest {
    private val day = ReviewPromptPolicy.MIN_USE_MILLIS

    @Test
    fun policyWaitsForEnoughCareOverMoreThanADay() {
        val history = ReviewHistory(careTasksDone = 5, firstCareTaskAtMillis = 0L)
        assertFalse(ReviewPromptPolicy.shouldAsk(history, nowMillis = day - 1, minCareTasks = 5))
        assertTrue(ReviewPromptPolicy.shouldAsk(history, nowMillis = day, minCareTasks = 5))
        assertFalse(ReviewPromptPolicy.shouldAsk(history.copy(careTasksDone = 4), nowMillis = day, minCareTasks = 5))
        assertFalse(
            ReviewPromptPolicy.shouldAsk(history.copy(lastPromptAtMillis = day), nowMillis = day * 2, minCareTasks = 5),
        )
    }

    @Test
    fun asksTheStoreOnceTheRulesAreMet() = runTest {
        val store = MemoryKeyValueStore()
        var asked = 0
        val analytics = RecordingAnalyticsTracker()
        val clock = MovableClock()
        val useCase = AskForReviewUseCase(
            history = StoredReviewHistoryRepository(store),
            prompter = { asked++ },
            featureFlags = FakeFeatureFlags(numbers = mutableMapOf(RemoteNumber.ReviewPromptMinCareTasks to 2L)),
            analytics = analytics,
            clock = clock,
            promptDelay = Duration.ZERO,
        )

        useCase.onCareTaskDone()
        clock.millis = day
        useCase.onCareTaskDone()
        useCase.onCareTaskDone()

        assertEquals(1, asked)
        assertEquals(listOf("review_prompt_requested"), analytics.names)
    }

    @Test
    fun remoteConfigCanTurnItOff() = runTest {
        var asked = 0
        val clock = MovableClock()
        val useCase = AskForReviewUseCase(
            history = StoredReviewHistoryRepository(MemoryKeyValueStore()),
            prompter = { asked++ },
            featureFlags = FakeFeatureFlags(
                flags = mutableMapOf(FeatureFlag.ReviewPromptEnabled to false),
                numbers = mutableMapOf(RemoteNumber.ReviewPromptMinCareTasks to 0L),
            ),
            analytics = RecordingAnalyticsTracker(),
            clock = clock,
            promptDelay = Duration.ZERO,
        )
        repeat(3) {
            useCase.onCareTaskDone()
            clock.millis += day
        }
        assertEquals(0, asked)
    }
}

private class MovableClock(var millis: Long = 0L) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}
