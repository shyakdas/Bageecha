package com.bageecha.core.analytics

import com.bageecha.core.crash.CrashKeys
import com.bageecha.core.crash.CrashReporter

/**
 * The one analytics wrapper the app logs through. It hands every event and screen view to [delegate]
 * (Firebase Analytics) and keeps Crashlytics in step: the current screen and the last event become
 * custom keys, and each leaves a breadcrumb, so a crash or caught error shows where the gardener was.
 * Only screen and event names reach Crashlytics, never parameters.
 */
class BreadcrumbAnalyticsTracker(
    private val delegate: AnalyticsTracker,
    private val crashReporter: CrashReporter,
) : AnalyticsTracker {
    override fun logEvent(event: AnalyticsEvent) {
        delegate.logEvent(event)
        crashReporter.setCustomKey(CrashKeys.LAST_EVENT, event.name)
        crashReporter.log("event: ${event.name}")
    }

    override fun logScreen(screenName: String) {
        delegate.logScreen(screenName)
        crashReporter.setCustomKey(CrashKeys.SCREEN, screenName)
        crashReporter.log("screen: $screenName")
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        delegate.setCollectionEnabled(enabled)
    }
}
