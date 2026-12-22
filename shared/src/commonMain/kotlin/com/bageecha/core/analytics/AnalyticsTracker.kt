package com.bageecha.core.analytics

/**
 * Records how the app is used: Firebase Analytics on Android and iOS, nothing in tests and builds
 * without Firebase. Never pass plant names, notes, photos, chat text or phone numbers in an event.
 */
interface AnalyticsTracker {
    fun logEvent(event: AnalyticsEvent)

    /** Records a screen view. [screenName] is a route name such as `today` (see [screenNameFor]). */
    fun logScreen(screenName: String)

    /** Turns collection on or off, from the privacy switches in Settings. */
    fun setCollectionEnabled(enabled: Boolean)
}
