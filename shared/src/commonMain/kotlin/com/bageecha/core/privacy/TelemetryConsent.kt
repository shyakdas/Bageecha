package com.bageecha.core.privacy

import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.performance.PerformanceMonitor

/**
 * Turns Firebase collection on or off to match the gardener's [DataSharing] choice. Firebase keeps
 * these switches across launches itself, so this runs only when the choice changes in Settings.
 */
class TelemetryConsent(
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter,
    private val performance: PerformanceMonitor,
) {
    fun apply(sharing: DataSharing) {
        analytics.setCollectionEnabled(sharing.usageData)
        performance.setCollectionEnabled(sharing.usageData)
        crashReporter.setCollectionEnabled(sharing.crashReports)
    }
}
