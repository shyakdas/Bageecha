package com.bageecha.core.analytics

import com.bageecha.core.crash.CrashKeys
import com.bageecha.testing.RecordingAnalyticsTracker
import com.bageecha.testing.RecordingCrashReporter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnalyticsTest {
    @Test
    fun screenNamesDropThePackageAndArguments() {
        assertEquals("today", screenNameFor("com.bageecha.navigation.AppDestination.Today"))
        assertEquals("plant-detail", screenNameFor("com.bageecha.navigation.AppDestination.PlantDetail/{plantId}"))
        assertEquals("verify-code", screenNameFor("com.bageecha.navigation.AppDestination.VerifyCode/{phoneNumber}"))
        assertEquals("add-plant", screenNameFor("com.bageecha.navigation.AppDestination.AddPlant?x=1"))
        assertNull(screenNameFor(null))
        assertNull(screenNameFor(" "))
    }

    @Test
    fun breadcrumbsGiveCrashlyticsTheScreenAndLastEventButNoParameters() {
        val analytics = RecordingAnalyticsTracker()
        val crashes = RecordingCrashReporter()
        val tracker = BreadcrumbAnalyticsTracker(analytics, crashes)

        tracker.logScreen("today")
        tracker.logEvent(AnalyticsEvent.CareTaskDone("water"))

        assertEquals(listOf("today"), analytics.screens)
        assertEquals(listOf("care_task_done"), analytics.names)
        assertEquals("today", crashes.keys[CrashKeys.SCREEN])
        assertEquals("care_task_done", crashes.keys[CrashKeys.LAST_EVENT])
        assertEquals(listOf("screen: today", "event: care_task_done"), crashes.logs)
        assertTrue(crashes.logs.none { "water" in it })
    }

    @Test
    fun everyEventNameAndKeyFollowsFirebaseRules() {
        val events = listOf(
            AnalyticsEvent.SignInStarted(AnalyticsEvent.SignInMethod.Phone),
            AnalyticsEvent.SignInFailed(AnalyticsEvent.SignInMethod.Google, "other"),
            AnalyticsEvent.PlantAdded("rose", aiFilled = true, feedSchedule = false),
            AnalyticsEvent.HealthCheckFinished("healthy", plantPicked = true),
            AnalyticsEvent.ReminderSaved("water", isNew = true, days = 7),
            AnalyticsEvent.AnnouncementShown("x".repeat(300)),
            AnalyticsEvent.ReviewPromptRequested(careTasksDone = 12),
            AnalyticsEvent.ExperimentExposure("today_layout", "b"),
        )
        val name = Regex("[a-z][a-z0-9_]{0,39}")
        events.forEach { event ->
            assertTrue(event.name.matches(name), event.name)
            event.params.forEach { (key, value) ->
                assertTrue(key.matches(name), key)
                assertTrue(value.length <= AnalyticsEvent.MAX_PARAM_LENGTH, key)
            }
        }
    }

    @Test
    fun countsGoInBuckets() {
        assertEquals("0", AnalyticsEvent.countBucket(0))
        assertEquals("1-5", AnalyticsEvent.countBucket(5))
        assertEquals("6-20", AnalyticsEvent.countBucket(6))
        assertEquals("21+", AnalyticsEvent.countBucket(21))
    }
}
