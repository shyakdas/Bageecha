package com.bageecha.core.performance

/**
 * Times slow work on the phone (Firebase Performance Monitoring on Android and iOS). App start,
 * screen rendering and network calls are measured on their own; this is for custom traces. Never
 * put plant names, notes or chat text in a trace name, metric or attribute.
 */
interface PerformanceMonitor {
    /** A trace that is not running yet: call [PerformanceTrace.start], or use [measure]. */
    fun createTrace(name: String): PerformanceTrace

    fun setCollectionEnabled(enabled: Boolean)
}

/** One timed piece of work, with optional counts ([putMetric]) and labels ([putAttribute]). */
interface PerformanceTrace {
    fun start()

    fun putMetric(name: String, value: Long)

    fun putAttribute(name: String, value: String)

    fun stop()
}

/** Starts this trace, runs [block] and stops the trace, even when [block] throws. */
inline fun <T> PerformanceTrace.measure(block: (PerformanceTrace) -> T): T {
    start()
    try {
        return block(this)
    } finally {
        stop()
    }
}

/** Custom trace names, as they appear in the Firebase console. */
object TraceName {
    /** Gemini naming a plant from a photo on Add plant. */
    const val PLANT_IDENTIFY = "ai_plant_identify"

    /** Gemini checking a plant's health from a photo on Scan. */
    const val HEALTH_CHECK = "ai_health_check"

    /** Gemini answering a question in the plant helper chat. */
    const val PLANT_CHAT = "ai_plant_chat"
}

/** Custom trace attributes and metrics. */
object TraceKey {
    /** `ok` or `failed`. */
    const val RESULT = "result"

    /** The photo's size in kilobytes. */
    const val PHOTO_KB = "photo_kb"

    /** How many messages went with a chat question. */
    const val TURNS = "turns"
}
