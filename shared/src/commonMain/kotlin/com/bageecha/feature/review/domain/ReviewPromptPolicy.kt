package com.bageecha.feature.review.domain

/**
 * When to ask for a rating: only after the gardener has ticked off a few care jobs, has used the app
 * on more than one day, and has not been asked in the last four months. Both stores add their own
 * caps (Apple: three times a year), so this only decides when asking makes sense.
 */
object ReviewPromptPolicy {
    const val MIN_USE_MILLIS = 24L * 60 * 60 * 1000
    const val MIN_GAP_MILLIS = 120L * 24 * 60 * 60 * 1000

    fun shouldAsk(history: ReviewHistory, nowMillis: Long, minCareTasks: Long): Boolean {
        val firstCareTask = history.firstCareTaskAtMillis ?: return false
        val lastPrompt = history.lastPromptAtMillis
        return history.careTasksDone >= minCareTasks &&
            nowMillis - firstCareTask >= MIN_USE_MILLIS &&
            (lastPrompt == null || nowMillis - lastPrompt >= MIN_GAP_MILLIS)
    }
}
