package com.bageecha.feature.assistant

import com.bageecha.core.performance.TraceKey
import com.bageecha.core.performance.TraceName
import com.bageecha.feature.assistant.data.AiTelemetry
import com.bageecha.feature.assistant.data.MeasuredPlantChat
import com.bageecha.feature.assistant.data.MeasuredPlantHealthChecker
import com.bageecha.testing.FakeChat
import com.bageecha.testing.FakeHealthChecker
import com.bageecha.testing.RecordingAnalyticsTracker
import com.bageecha.testing.RecordingCrashReporter
import com.bageecha.testing.RecordingPerformanceMonitor
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MeasuredAiTest {
    private val analytics = RecordingAnalyticsTracker()
    private val crashes = RecordingCrashReporter()
    private val performance = RecordingPerformanceMonitor()
    private val telemetry = AiTelemetry(analytics, crashes, performance)

    @Test
    fun aHealthCheckIsTimedAndLoggedWithoutThePlantName() = runTest {
        val checker = MeasuredPlantHealthChecker(FakeHealthChecker(), telemetry)

        checker.check(ByteArray(2_048), "en", plantName = "Asha's rose")

        val trace = performance.traces.single()
        assertEquals(TraceName.HEALTH_CHECK, trace.name)
        assertTrue(trace.started && trace.stopped)
        assertEquals(2L, trace.metrics[TraceKey.PHOTO_KB])
        assertEquals("ok", trace.attributes[TraceKey.RESULT])
        val event = analytics.events.single()
        assertEquals("health_check_finished", event.name)
        assertEquals(mapOf("result" to "needs_care", "plant_picked" to "true"), event.params)
    }

    @Test
    fun aFailedAnswerIsReportedAndStillThrown() = runTest {
        val chat = MeasuredPlantChat(FakeChat { error("Gemini is busy") }, telemetry)

        assertFailsWith<IllegalStateException> { chat.replyStream("instructions", emptyList()).toList() }

        assertEquals("failed", performance.traces.single().attributes[TraceKey.RESULT])
        assertEquals(1, crashes.nonFatals.size)
        assertEquals(mapOf("result" to "failed"), analytics.events.single().params)
    }

    @Test
    fun aStreamedAnswerIsTimedOnceItEnds() = runTest {
        val chat = MeasuredPlantChat(FakeChat(), telemetry)

        val pieces = chat.replyStream("instructions", emptyList()).toList()

        assertEquals("Water it in the morning.", pieces.last())
        val trace = performance.traces.single()
        assertEquals(TraceName.PLANT_CHAT, trace.name)
        assertTrue(trace.started && trace.stopped)
        assertEquals("ok", trace.attributes[TraceKey.RESULT])
        assertEquals(mapOf("result" to "answered"), analytics.events.single().params)
    }
}
