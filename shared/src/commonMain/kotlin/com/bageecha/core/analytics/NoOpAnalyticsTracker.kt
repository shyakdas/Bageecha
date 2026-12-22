package com.bageecha.core.analytics

/** Drops every event. Used in tests, previews and builds without Firebase. */
object NoOpAnalyticsTracker : AnalyticsTracker {
    override fun logEvent(event: AnalyticsEvent) = Unit

    override fun logScreen(screenName: String) = Unit

    override fun setCollectionEnabled(enabled: Boolean) = Unit
}
