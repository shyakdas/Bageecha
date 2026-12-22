package com.bageecha.core.firebase

import android.os.Bundle
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.google.firebase.analytics.FirebaseAnalytics

/** Sends [AnalyticsEvent]s and screen views to Firebase Analytics. */
class FirebaseAnalyticsTracker(private val analytics: FirebaseAnalytics) : AnalyticsTracker {
    override fun logEvent(event: AnalyticsEvent) {
        val bundle = Bundle()
        event.params.forEach { (key, value) -> bundle.putString(key, value) }
        analytics.logEvent(event.name, bundle)
    }

    override fun logScreen(screenName: String) {
        val bundle = Bundle()
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        analytics.setAnalyticsCollectionEnabled(enabled)
    }
}
