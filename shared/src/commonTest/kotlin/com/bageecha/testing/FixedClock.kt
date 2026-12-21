package com.bageecha.testing

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Monday 21 December 2026, 18:30 UTC: the evening the prototype shows. */
@OptIn(ExperimentalTime::class)
object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-12-21T18:30:00Z")
}
