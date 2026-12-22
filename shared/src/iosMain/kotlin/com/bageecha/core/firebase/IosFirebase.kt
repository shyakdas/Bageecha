package com.bageecha.core.firebase

import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.config.FeatureFlag
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.experiments.Experiment
import com.bageecha.core.performance.PerformanceMonitor

/**
 * Firebase Analytics, Crashlytics, Performance Monitoring and Remote Config, implemented in Swift
 * (iosApp/iosApp/FirebaseSetup.swift) with the Firebase iOS SDK and handed to
 * `BageechaIos.start(...)`. Swift passes nil when the build has no GoogleService-Info.plist.
 */
interface IosFirebaseTelemetry {
    val analytics: AnalyticsTracker
    val crashReporter: CrashReporter
    val performanceMonitor: PerformanceMonitor
    val flagReader: IosRemoteFlagReader
}

/**
 * Reads Remote Config values. Implemented in Swift (FirebaseRemoteConfig), which also fetches new
 * values at launch, so Kotlin never waits on the network.
 */
interface IosRemoteFlagReader {
    fun boolValue(key: String, defaultValue: Boolean): Boolean

    fun longValue(key: String, defaultValue: Long): Long

    fun stringValue(key: String, defaultValue: String): String
}

/** [FeatureFlags] backed by Swift's Remote Config; Swift fetches at launch, so [refresh] does nothing. */
class IosFeatureFlags(private val reader: IosRemoteFlagReader) : FeatureFlags {
    override fun isEnabled(flag: FeatureFlag): Boolean = reader.boolValue(flag.key, flag.defaultValue)

    override fun number(setting: RemoteNumber): Long = reader.longValue(setting.key, setting.defaultValue)

    override fun text(setting: RemoteText): String = reader.stringValue(setting.key, setting.defaultValue)

    override fun experimentValue(experiment: Experiment): String =
        reader.stringValue(experiment.key, experiment.control)

    override suspend fun refresh() = Unit
}
