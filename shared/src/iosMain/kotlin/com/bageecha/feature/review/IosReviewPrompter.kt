package com.bageecha.feature.review

import com.bageecha.feature.review.domain.ReviewPrompter
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

/**
 * StoreKit's rating sheet over the active window scene. iOS shows it at most three times a year,
 * always in debug builds and never in TestFlight, and never says what the gardener did.
 */
class IosReviewPrompter : ReviewPrompter {
    // SKStoreReviewController is deprecated in iOS 18 in favour of the Swift-only AppStore.requestReview,
    // but it still works and is the only form Kotlin can call.
    @Suppress("DEPRECATION")
    override fun requestReview() {
        val scene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: return
        SKStoreReviewController.requestReviewInScene(scene)
    }
}
