package com.bageecha.core.firebase

import com.bageecha.core.performance.PerformanceMonitor
import com.bageecha.core.performance.PerformanceTrace
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace

/** Custom traces for Firebase Performance Monitoring. App start and screen rendering are automatic. */
class FirebasePerformanceMonitor(private val performance: FirebasePerformance) : PerformanceMonitor {
    override fun createTrace(name: String): PerformanceTrace = FirebasePerformanceTrace(performance.newTrace(name))

    override fun setCollectionEnabled(enabled: Boolean) {
        performance.isPerformanceCollectionEnabled = enabled
    }
}

private class FirebasePerformanceTrace(private val trace: Trace) : PerformanceTrace {
    override fun start() = trace.start()

    override fun putMetric(name: String, value: Long) = trace.putMetric(name, value)

    override fun putAttribute(name: String, value: String) = trace.putAttribute(name, value)

    override fun stop() = trace.stop()
}
