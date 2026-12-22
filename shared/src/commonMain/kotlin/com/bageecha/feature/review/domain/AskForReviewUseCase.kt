package com.bageecha.feature.review.domain

import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.config.FeatureFlag
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.crash.NoOpCrashReporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Counts care jobs ticked off and, when [ReviewPromptPolicy] says so, asks the store for a rating a
 * moment after the tick, so the gardener sees it done first. Remote Config can turn it off
 * (`review_prompt_enabled`) or change how many jobs come first (`review_prompt_min_care_tasks`).
 */
@Suppress("LongParameterList") // Defaults keep the tests short; Koin passes the first five.
class AskForReviewUseCase(
    private val history: ReviewHistoryRepository,
    private val prompter: ReviewPrompter,
    private val featureFlags: FeatureFlags,
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter = NoOpCrashReporter,
    private val clock: Clock = Clock.System,
    private val promptDelay: Duration = DefaultPromptDelay,
) : ReviewMoments {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun onCareTaskDone() {
        try {
            val now = clock.now().toEpochMilliseconds()
            val updated = history.recordCareTaskDone(now)
            val minCareTasks = featureFlags.number(RemoteNumber.ReviewPromptMinCareTasks)
            if (featureFlags.isEnabled(FeatureFlag.ReviewPromptEnabled) &&
                ReviewPromptPolicy.shouldAsk(updated, now, minCareTasks)
            ) {
                delay(promptDelay)
                history.markPrompted(clock.now().toEpochMilliseconds())
                analytics.logEvent(AnalyticsEvent.ReviewPromptRequested(careTasksDone = updated.careTasksDone))
                prompter.requestReview()
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // A rating prompt is never worth breaking a care tick for.
            crashReporter.recordNonFatal(exception)
        }
    }

    private companion object {
        val DefaultPromptDelay = 1_200.milliseconds
    }
}
