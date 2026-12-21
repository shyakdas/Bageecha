package com.bageecha.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The calendar day an instant falls on, in the given time zone. */
fun Instant.localDate(timeZone: TimeZone): LocalDate = toLocalDateTime(timeZone).date

/** An instant from stored epoch milliseconds, or null when nothing was stored. */
fun Long?.toInstantOrNull(): Instant? = this?.let { Instant.fromEpochMilliseconds(it) }
