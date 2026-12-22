package com.bageecha.feature.assistant.data

import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.performance.PerformanceMonitor
import com.bageecha.core.performance.TraceKey
import com.bageecha.core.performance.TraceName
import com.bageecha.core.performance.measure
import com.bageecha.feature.assistant.domain.ChatTurn
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.identify.domain.PlantGuess
import com.bageecha.feature.identify.domain.PlantIdentifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * The telemetry every Gemini call shares: a Performance Monitoring trace around the call, an
 * analytics event with how it ended, and a Crashlytics non-fatal when it failed. Only fixed words and
 * sizes are recorded, never the photo, the plant's name or the chat text.
 */
class AiTelemetry(
    private val analytics: AnalyticsTracker,
    private val crashReporter: CrashReporter,
    private val performance: PerformanceMonitor,
) {
    /** Runs [call] inside a trace named [traceName]; on failure reports it and throws it on. */
    @Suppress("TooGenericExceptionCaught")
    internal suspend fun <T> measure(
        traceName: String,
        metrics: Map<String, Long>,
        call: suspend () -> T,
    ): T = performance.createTrace(traceName).measure { trace ->
        metrics.forEach { (name, value) -> trace.putMetric(name, value) }
        try {
            call().also { trace.putAttribute(TraceKey.RESULT, RESULT_OK) }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            trace.putAttribute(TraceKey.RESULT, RESULT_FAILED)
            crashReporter.log("ai: $traceName failed")
            crashReporter.recordNonFatal(exception)
            throw exception
        }
    }

    internal fun log(event: AnalyticsEvent) = analytics.logEvent(event)

    internal companion object {
        const val RESULT_OK = "ok"
        const val RESULT_FAILED = "failed"
        private const val BYTES_PER_KB = 1_024

        fun photoKb(photo: ByteArray): Long = (photo.size / BYTES_PER_KB).toLong()
    }
}

/** [PlantIdentifier] with a trace, an event and crash reporting around [delegate]. */
class MeasuredPlantIdentifier(
    private val delegate: PlantIdentifier,
    private val telemetry: AiTelemetry,
) : PlantIdentifier {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun identify(photoJpeg: ByteArray, languageTag: String): PlantGuess {
        val guess = try {
            telemetry.measure(TraceName.PLANT_IDENTIFY, mapOf(TraceKey.PHOTO_KB to AiTelemetry.photoKb(photoJpeg))) {
                delegate.identify(photoJpeg, languageTag)
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            telemetry.log(AnalyticsEvent.PlantIdentified(result = AiTelemetry.RESULT_FAILED))
            throw exception
        }
        telemetry.log(AnalyticsEvent.PlantIdentified(result = if (guess.isPlant) "plant" else "not_plant"))
        return guess
    }
}

/** [PlantHealthChecker] with a trace, an event and crash reporting around [delegate]. */
class MeasuredPlantHealthChecker(
    private val delegate: PlantHealthChecker,
    private val telemetry: AiTelemetry,
) : PlantHealthChecker {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun check(photoJpeg: ByteArray, languageTag: String, plantName: String?): HealthCheck {
        val picked = plantName != null
        val check = try {
            telemetry.measure(TraceName.HEALTH_CHECK, mapOf(TraceKey.PHOTO_KB to AiTelemetry.photoKb(photoJpeg))) {
                delegate.check(photoJpeg, languageTag, plantName)
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            telemetry.log(AnalyticsEvent.HealthCheckFinished(result = AiTelemetry.RESULT_FAILED, plantPicked = picked))
            throw exception
        }
        val result = when {
            !check.isPlant -> "not_plant"
            check.needsCare -> "needs_care"
            else -> "healthy"
        }
        telemetry.log(AnalyticsEvent.HealthCheckFinished(result = result, plantPicked = picked))
        return check
    }
}

/** [PlantChat] with a trace, an event and crash reporting around [delegate]'s whole streamed answer. */
class MeasuredPlantChat(
    private val delegate: PlantChat,
    private val telemetry: AiTelemetry,
) : PlantChat {
    @Suppress("TooGenericExceptionCaught")
    override fun replyStream(instructions: String, turns: List<ChatTurn>): Flow<String> = flow {
        try {
            telemetry.measure(TraceName.PLANT_CHAT, mapOf(TraceKey.TURNS to turns.size.toLong())) {
                emitAll(delegate.replyStream(instructions, turns))
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            telemetry.log(AnalyticsEvent.PlantChatAnswered(result = AiTelemetry.RESULT_FAILED))
            throw exception
        }
        telemetry.log(AnalyticsEvent.PlantChatAnswered(result = "answered"))
    }
}
