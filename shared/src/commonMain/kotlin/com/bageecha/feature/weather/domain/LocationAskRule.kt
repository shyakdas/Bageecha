package com.bageecha.feature.weather.domain

import com.bageecha.core.time.localDate
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * When to ask for the phone's location again after the owner said no: at most twice in any seven
 * days and never twice on one day. (Only while no town is set at all; the caller checks that.)
 * Times are epoch milliseconds.
 */
object LocationAskRule {
    private const val MAX_ASKS = 2
    private const val WINDOW_DAYS = 7
    private val windowMillis = WINDOW_DAYS.days.inWholeMilliseconds

    fun shouldAsk(nowMillis: Long, askedAtMillis: List<Long>, timeZone: TimeZone): Boolean {
        val today = dayOf(nowMillis, timeZone)
        return recentAsks(nowMillis, askedAtMillis).size < MAX_ASKS &&
            askedAtMillis.none { dayOf(it, timeZone) == today }
    }

    /** The asks that still count against the limit: those in the last seven days. */
    fun recentAsks(nowMillis: Long, askedAtMillis: List<Long>): List<Long> =
        askedAtMillis.filter { it > nowMillis - windowMillis }

    private fun dayOf(millis: Long, timeZone: TimeZone) = Instant.fromEpochMilliseconds(millis).localDate(timeZone)
}
