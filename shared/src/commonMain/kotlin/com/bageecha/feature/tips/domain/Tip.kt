package com.bageecha.feature.tips.domain

/**
 * A place on screen a first-run tip can point at. [opensSomething] is true when tapping it takes the
 * person somewhere (the card then says "Show me"); false when the tip only explains it ("Got it").
 */
enum class TipId(val opensSomething: Boolean) {
    AddPlant(true),
    AddReminder(true),
    MarkWatered(false),
    TodayList(false),
    HealthCheck(true),
    TabToday(true),
    TabGarden(true),
    TabReminders(true),
}

/**
 * The steps of the first-run guide, in order. Each points at the first of its [targets] that is on
 * screen: the button itself where it is showing, otherwise the bottom-bar tab that leads to it.
 */
enum class TipStep(val targets: List<TipId>) {
    AddPlant(listOf(TipId.AddPlant, TipId.TabGarden)),
    Reminder(listOf(TipId.AddReminder, TipId.TabReminders)),
    TodayList(listOf(TipId.MarkWatered, TipId.TodayList, TipId.TabToday)),
    HealthCheck(listOf(TipId.HealthCheck, TipId.TabToday)),
}

/** What the big button on a tip card does. */
enum class TipButton {
    /** Opens what the tip points at. */
    ShowMe,

    /** The tip only explains something; the person has read it. */
    GotIt,

    /** The person has already done this step another way; go on to the next one. */
    Next,
}

/** How far the person is through the guide, kept on this phone. */
data class TipProgress(
    /** The guide has begun: on a new garden, or after "Show tips again". */
    val started: Boolean = false,
    /** The person tapped Skip tips. */
    val finished: Boolean = false,
    val done: Set<TipStep> = emptySet(),
)

/** The numbers in the garden that tell whether a step has been done. */
data class GardenCounts(
    val plants: Int,
    val reminders: Int,
    /** Jobs on today's list marked done today. */
    val doneToday: Int,
)
