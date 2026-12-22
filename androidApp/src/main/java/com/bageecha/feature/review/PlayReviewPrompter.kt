package com.bageecha.feature.review

import android.app.Activity
import android.util.Log
import com.bageecha.feature.review.domain.ReviewPrompter
import com.google.android.play.core.review.ReviewManager
import java.lang.ref.WeakReference

/**
 * Google Play's in-app review sheet. Play decides whether it appears (it has a quota and never shows
 * in debug or sideloaded builds) and never says what the gardener did, so the app carries on either
 * way. [MainActivity][com.bageecha.MainActivity] attaches itself, because the sheet needs an Activity.
 */
class PlayReviewPrompter(private val reviewManager: ReviewManager) : ReviewPrompter {
    private var activity = WeakReference<Activity>(null)

    fun attach(host: Activity) {
        activity = WeakReference(host)
    }

    fun detach(host: Activity) {
        if (activity.get() === host) activity = WeakReference(null)
    }

    override fun requestReview() {
        reviewManager.requestReviewFlow().addOnCompleteListener { request ->
            val host = activity.get()
            if (request.isSuccessful && host != null && !host.isFinishing) {
                reviewManager.launchReviewFlow(host, request.result)
            } else {
                Log.i(LOG_TAG, "Review sheet not shown", request.exception)
            }
        }
    }

    private companion object {
        const val LOG_TAG = "InAppReview"
    }
}
