package com.bageecha.feature.reminders.data

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.OwnerPaths
import com.bageecha.core.data.decode
import com.bageecha.core.data.enumOrDefault
import com.bageecha.core.data.perOwner
import com.bageecha.core.data.toFields
import com.bageecha.core.data.uid
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.reminders.domain.Reminder
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.time.Clock

/** `users/{uid}/reminders/{reminderId}`. Days are ISO numbers, Monday = 1. */
@Serializable
internal data class ReminderDocument(
    val type: String = ReminderType.Water.name,
    val bedName: String? = null,
    val hour: Int = 0,
    val minute: Int = 0,
    val days: List<Int> = emptyList(),
    val on: Boolean = true,
    val addedAt: Long = 0,
) {
    fun toReminder(id: String) = Reminder(
        id = id,
        time = LocalTime(hour.coerceIn(0, LAST_HOUR), minute.coerceIn(0, LAST_MINUTE)),
        type = enumOrDefault(type, ReminderType.Water),
        bedName = bedName,
        days = DayOfWeek.entries.filterTo(mutableSetOf()) { it.isoDayNumber in days },
        isOn = on,
    )

    // Not private: the serialization plugin puts serializer() on this companion.
    companion object {
        private const val LAST_HOUR = 23
        private const val LAST_MINUTE = 59
    }
}

/** The owner's reminders in Firestore. [ReminderNotifier] turns them into phone notifications. */
class FirestoreReminderRepository(
    private val store: DocumentStore,
    private val auth: AuthRepository,
    private val clock: Clock = Clock.System,
) : ReminderRepository {
    override fun observeReminders(): Flow<List<Reminder>> = auth.perOwner(emptyList()) { uid ->
        store.observeCollection(OwnerPaths.reminders(uid)).map { docs ->
            docs.map { it.decode<ReminderDocument>().toReminder(it.id) }.sortedBy { it.time }
        }
    }

    override suspend fun setOn(reminderId: String, on: Boolean) {
        val uid = auth.uid ?: return
        store.merge(OwnerPaths.reminder(uid, reminderId), buildJsonObject { put("on", JsonPrimitive(on)) })
    }

    override suspend fun add(type: ReminderType, bedName: String?, time: LocalTime, days: Set<DayOfWeek>): Reminder {
        val uid = checkNotNull(auth.uid) { "Sign in before adding reminders" }
        val id = store.newId()
        val document = ReminderDocument(
            type = type.name,
            bedName = bedName?.trim()?.ifEmpty { null },
            hour = time.hour,
            minute = time.minute,
            days = days.map { it.isoDayNumber }.sorted(),
            on = true,
            addedAt = clock.now().toEpochMilliseconds(),
        )
        store.merge(OwnerPaths.reminder(uid, id), document.toFields())
        return document.toReminder(id)
    }

    override suspend fun update(
        reminderId: String,
        type: ReminderType,
        bedName: String?,
        time: LocalTime,
        days: Set<DayOfWeek>,
    ) {
        val uid = auth.uid ?: return
        val fields = buildJsonObject {
            put("type", JsonPrimitive(type.name))
            put("bedName", JsonPrimitive(bedName?.trim()?.ifEmpty { null }))
            put("hour", JsonPrimitive(time.hour))
            put("minute", JsonPrimitive(time.minute))
            put("days", JsonArray(days.map { it.isoDayNumber }.sorted().map { JsonPrimitive(it) }))
        }
        store.merge(OwnerPaths.reminder(uid, reminderId), fields)
    }

    override suspend fun delete(reminderId: String) {
        val uid = auth.uid ?: return
        store.delete(OwnerPaths.reminder(uid, reminderId))
    }
}
