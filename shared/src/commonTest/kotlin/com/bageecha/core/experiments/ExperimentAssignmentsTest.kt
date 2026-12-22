package com.bageecha.core.experiments

import com.bageecha.testing.FakeFeatureFlags
import com.bageecha.testing.RecordingAnalyticsTracker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExperimentAssignmentsTest {
    private val experiment = Experiment("today_layout", listOf("a", "b"))

    @Test
    fun readsTheVariantAndLogsExposureOncePerLaunch() {
        val analytics = RecordingAnalyticsTracker()
        val assignments =
            ExperimentAssignments(FakeFeatureFlags(experiments = mutableMapOf("today_layout" to "b")), analytics)

        assertEquals("b", assignments.variant(experiment))
        assertEquals("b", assignments.variant(experiment))
        assertEquals(listOf("experiment_exposure"), analytics.names)
        assertEquals(mapOf("experiment" to "today_layout", "variant" to "b"), analytics.events.single().params)
    }

    @Test
    fun anUnknownValueGivesTheControl() {
        val assignments = ExperimentAssignments(
            FakeFeatureFlags(experiments = mutableMapOf("today_layout" to "zzz")),
            RecordingAnalyticsTracker(),
        )
        assertEquals("a", assignments.variant(experiment))
    }

    @Test
    fun keysMustBeSnakeCase() {
        assertFailsWith<IllegalArgumentException> { Experiment("Today-Layout", listOf("a")) }
        assertFailsWith<IllegalArgumentException> { Experiment("today", emptyList()) }
    }
}
