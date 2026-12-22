package com.bageecha.feature.review.domain

/** What the review rules need to know, kept on the phone only. */
data class ReviewHistory(
    val careTasksDone: Int = 0,
    val firstCareTaskAtMillis: Long? = null,
    val lastPromptAtMillis: Long? = null,
)

interface ReviewHistoryRepository {
    /** Counts one more care job ticked off and returns the updated history. */
    fun recordCareTaskDone(nowMillis: Long): ReviewHistory

    /** Remembers that the rating sheet was requested. */
    fun markPrompted(nowMillis: Long)
}
