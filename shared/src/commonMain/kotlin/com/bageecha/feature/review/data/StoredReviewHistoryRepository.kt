package com.bageecha.feature.review.data

import com.bageecha.core.data.KeyValueStore
import com.bageecha.feature.review.domain.ReviewHistory
import com.bageecha.feature.review.domain.ReviewHistoryRepository

/** Keeps the review prompt history in the phone's own settings store, never in the cloud. */
class StoredReviewHistoryRepository(
    private val store: KeyValueStore,
) : ReviewHistoryRepository {
    override fun recordCareTaskDone(nowMillis: Long): ReviewHistory {
        val done = (store.getString(KEY_DONE)?.toIntOrNull() ?: 0) + 1
        val first = store.getString(KEY_FIRST)?.toLongOrNull() ?: nowMillis
        store.putString(KEY_DONE, done.toString())
        store.putString(KEY_FIRST, first.toString())
        return ReviewHistory(
            careTasksDone = done,
            firstCareTaskAtMillis = first,
            lastPromptAtMillis = store.getString(KEY_LAST_PROMPT)?.toLongOrNull(),
        )
    }

    override fun markPrompted(nowMillis: Long) {
        store.putString(KEY_LAST_PROMPT, nowMillis.toString())
    }

    private companion object {
        const val KEY_DONE = "review_care_tasks_done"
        const val KEY_FIRST = "review_first_care_task_at"
        const val KEY_LAST_PROMPT = "review_last_prompt_at"
    }
}
