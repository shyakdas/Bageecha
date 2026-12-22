package com.bageecha.feature.review.domain

/**
 * Shows the store's own rating sheet: Google Play's in-app review on Android, StoreKit on iOS. The
 * stores decide whether it really appears (they cap how often) and never say what the gardener chose.
 */
fun interface ReviewPrompter {
    /** Asks the store to show its rating sheet over the current screen. Call on the main thread. */
    fun requestReview()
}

/** Happy moments that may lead to a review prompt. ViewModels report them; the rules live elsewhere. */
fun interface ReviewMoments {
    /** A care job (water, check, feed) was ticked off on Today. */
    suspend fun onCareTaskDone()
}

/** Ignores every moment. The default in ViewModels, so tests and previews never prompt. */
val NoReviewMoments = ReviewMoments {}
