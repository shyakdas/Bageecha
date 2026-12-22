package com.bageecha.feature.reminders

import com.bageecha.feature.reminders.data.FirestoreReminderRepository
import com.bageecha.feature.reminders.data.ReminderNotifier
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderNotice
import com.bageecha.feature.reminders.domain.ReminderPlan
import com.bageecha.feature.reminders.domain.ReminderScheduler
import com.bageecha.feature.reminders.domain.ReminderTexts
import com.bageecha.feature.reminders.domain.ReminderType
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.testing.FixedClock
import com.bageecha.testing.InMemoryDocumentStore
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.TestAuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderNotifierTest {
    private val store = InMemoryDocumentStore()
    private val auth = TestAuthRepository()
    private val reminders = FirestoreReminderRepository(store, auth, FixedClock)
    private val settings = StoredSettingsRepository(MemoryKeyValueStore())
    private val scheduler = RecordingScheduler()

    /** Runs the notifier for the rest of the test; it follows every change straight away. */
    private fun TestScope.startNotifier() {
        val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        ReminderNotifier(reminders, settings, auth, WordTexts(), scheduler).start(scope)
        advanceUntilIdle()
    }

    private val scheduled: List<ReminderPlan> get() = scheduler.plans

    @Test
    fun anAddedReminderIsScheduledWithItsText() = runTest {
        startNotifier()
        val added = reminders.add(ReminderType.Water, "Terrace pots", LocalTime(7, 0), setOf(DayOfWeek.MONDAY))
        advanceUntilIdle()

        val alarm = scheduled.last().alarms.single()
        assertEquals(added.id, alarm.id)
        assertEquals(LocalTime(7, 0), alarm.time)
        assertEquals(setOf(DayOfWeek.MONDAY), alarm.days)
        assertEquals("Water Terrace pots en", alarm.title)
        assertEquals("tip Water", alarm.body)
        assertEquals("Care reminders en", scheduled.last().channelName)
    }

    @Test
    fun aReminderTurnedOffIsTakenAway() = runTest {
        val kept = reminders.add(ReminderType.Feed, null, LocalTime(8, 0))
        val off = reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        startNotifier()
        assertEquals(2, scheduled.last().alarms.size)

        reminders.setOn(off.id, false)
        advanceUntilIdle()
        assertEquals(listOf(kept.id), scheduled.last().alarms.map { it.id })
    }

    @Test
    fun aDeletedReminderIsTakenAway() = runTest {
        val gone = reminders.add(ReminderType.Check, null, LocalTime(18, 0))
        startNotifier()
        reminders.delete(gone.id)
        advanceUntilIdle()
        assertTrue(scheduled.last().alarms.isEmpty())
    }

    @Test
    fun switchingNotificationsOffTakesEverythingAwayAndOnPutsItBack() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        startNotifier()

        settings.setNotificationsOn(false)
        advanceUntilIdle()
        assertTrue(scheduled.last().alarms.isEmpty())

        settings.setNotificationsOn(true)
        advanceUntilIdle()
        assertEquals(1, scheduled.last().alarms.size)
    }

    @Test
    fun signingOutClearsEverything() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        startNotifier()
        assertEquals(1, scheduled.last().alarms.size)

        auth.signOut()
        advanceUntilIdle()
        assertTrue(scheduled.last().alarms.isEmpty())
    }

    @Test
    fun anotherAppLanguageRewritesTheText() = runTest {
        reminders.add(ReminderType.Mist, "Front garden", LocalTime(7, 0))
        startNotifier()

        settings.setLanguage(AppLanguage.Hindi)
        advanceUntilIdle()
        assertEquals("Mist Front garden hi", scheduled.last().alarms.single().title)
        assertEquals("Care reminders hi", scheduled.last().channelName)
    }

    @Test
    fun aChangeElsewhereDoesNotScheduleAgain() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        startNotifier()
        val before = scheduled.size

        settings.setNotificationsOn(true)
        advanceUntilIdle()
        assertEquals(before, scheduled.size)
    }

    @Test
    fun aFailedReadIsTriedAgain() = runTest {
        reminders.add(ReminderType.Water, null, LocalTime(7, 0))
        store.failReads = true
        startNotifier()
        assertTrue(scheduled.isEmpty())

        store.failReads = false
        advanceTimeBy(RETRY_MILLIS + 1)
        advanceUntilIdle()
        assertEquals(1, scheduled.last().alarms.size)
    }

    private class RecordingScheduler : ReminderScheduler {
        val plans = mutableListOf<ReminderPlan>()

        override fun sync(plan: ReminderPlan) {
            plans += plan
        }
    }

    /** Text that shows what it was made from: kind, bed and language. */
    private class WordTexts : ReminderTexts {
        override suspend fun notice(reminder: Reminder, language: AppLanguage) = ReminderNotice(
            title = "${reminder.type} ${reminder.bedName ?: "garden"} ${language.tag}",
            body = "tip ${reminder.type}",
        )

        override suspend fun channel(language: AppLanguage) =
            ReminderNotice(title = "Care reminders ${language.tag}", body = "about")
    }

    private companion object {
        const val RETRY_MILLIS = 30_000L
    }
}
