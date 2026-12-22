package com.bageecha.feature.reminders.data

import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderAlarm
import com.bageecha.feature.reminders.domain.ReminderPlan
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderScheduler
import com.bageecha.feature.reminders.domain.ReminderTexts
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.settings.domain.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

/**
 * Keeps the phone's scheduled notifications in step with the owner's reminders: every reminder
 * that is on, while Notifications is on in Settings, with its text in the app language. Turning a
 * reminder off, deleting it, switching Notifications off or signing out takes its notifications away.
 */
class ReminderNotifier(
    private val reminders: ReminderRepository,
    private val settings: SettingsRepository,
    private val auth: AuthRepository,
    private val texts: ReminderTexts,
    private val scheduler: ReminderScheduler,
) {
    /** Runs until [scope] ends; start it once, for the life of the app. */
    fun start(scope: CoroutineScope): Job = scope.launch {
        // Until Firebase says who is signed in the list reads empty; don't clear the phone for that.
        auth.isReady.first { it }
        val wanted = combine(ownerReminders(), settings.settings) { all, current ->
            val due = all.filter { it.isOn && it.days.isNotEmpty() }
            Wanted(reminders = if (current.notificationsOn) due else emptyList(), language = current.language)
        }
        wanted.distinctUntilChanged().collectLatest { latest -> runCatching { scheduler.sync(plan(latest)) } }
    }

    /** The owner's reminders; after a failed read it tries again rather than giving up. */
    private fun ownerReminders(): Flow<List<Reminder>> = reminders.observeReminders().retryWhen { _, _ ->
        delay(RETRY_MILLIS)
        true
    }

    private suspend fun plan(wanted: Wanted): ReminderPlan {
        val alarms = wanted.reminders.map { reminder ->
            val notice = texts.notice(reminder, wanted.language)
            ReminderAlarm(reminder.id, reminder.time, reminder.days, notice.title, notice.body)
        }
        val channel = texts.channel(wanted.language)
        return ReminderPlan(alarms, channelName = channel.title, channelDescription = channel.body)
    }

    private data class Wanted(val reminders: List<Reminder>, val language: AppLanguage)

    private companion object {
        const val RETRY_MILLIS = 30_000L
    }
}
