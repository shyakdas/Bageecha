package com.bageecha.testing

import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.config.FeatureFlag
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.experiments.Experiment
import com.bageecha.core.performance.PerformanceMonitor
import com.bageecha.core.performance.PerformanceTrace

/** Keeps every event and screen view, for asserting what the app logged. */
class RecordingAnalyticsTracker : AnalyticsTracker {
    val events = mutableListOf<AnalyticsEvent>()
    val screens = mutableListOf<String>()
    var collectionEnabled: Boolean? = null

    val names: List<String> get() = events.map { it.name }

    override fun logEvent(event: AnalyticsEvent) {
        events += event
    }

    override fun logScreen(screenName: String) {
        screens += screenName
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }
}

/** Keeps every breadcrumb, error and key. */
class RecordingCrashReporter : CrashReporter {
    val logs = mutableListOf<String>()
    val nonFatals = mutableListOf<Throwable>()
    val keys = mutableMapOf<String, String>()
    var collectionEnabled: Boolean? = null

    override fun log(message: String) {
        logs += message
    }

    override fun recordNonFatal(throwable: Throwable) {
        nonFatals += throwable
    }

    override fun setCustomKey(key: String, value: String) {
        keys[key] = value
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }
}

/** Keeps every trace with its metrics and attributes. */
class RecordingPerformanceMonitor : PerformanceMonitor {
    val traces = mutableListOf<RecordedTrace>()
    var collectionEnabled: Boolean? = null

    override fun createTrace(name: String): PerformanceTrace = RecordedTrace(name).also { traces += it }

    override fun setCollectionEnabled(enabled: Boolean) {
        collectionEnabled = enabled
    }
}

class RecordedTrace(val name: String) : PerformanceTrace {
    var started = false
    var stopped = false
    val metrics = mutableMapOf<String, Long>()
    val attributes = mutableMapOf<String, String>()

    override fun start() {
        started = true
    }

    override fun putMetric(name: String, value: Long) {
        metrics[name] = value
    }

    override fun putAttribute(name: String, value: String) {
        attributes[name] = value
    }

    override fun stop() {
        stopped = true
    }
}

/** Remote settings with values set by the test; anything not set returns its default. */
class FakeFeatureFlags(
    val flags: MutableMap<FeatureFlag, Boolean> = mutableMapOf(),
    val numbers: MutableMap<RemoteNumber, Long> = mutableMapOf(),
    val texts: MutableMap<RemoteText, String> = mutableMapOf(),
    val experiments: MutableMap<String, String> = mutableMapOf(),
) : FeatureFlags {
    var refreshes = 0

    /** Applied on [refresh], as if Remote Config fetched them. */
    var onRefresh: () -> Unit = {}

    override fun isEnabled(flag: FeatureFlag): Boolean = flags[flag] ?: flag.defaultValue

    override fun number(setting: RemoteNumber): Long = numbers[setting] ?: setting.defaultValue

    override fun text(setting: RemoteText): String = texts[setting] ?: setting.defaultValue

    override fun experimentValue(experiment: Experiment): String = experiments[experiment.key] ?: experiment.control

    override suspend fun refresh() {
        refreshes++
        onRefresh()
    }
}
