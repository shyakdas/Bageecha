package com.bageecha.feature.announcement.domain

/** A message from the team shown as a banner, set in Remote Config (outages, news). */
data class Announcement(
    val id: String,
    val message: String,
    val level: AnnouncementLevel = AnnouncementLevel.Info,
    val link: AnnouncementLink? = null,
)

enum class AnnouncementLevel {
    Info,
    Warning,
}

/** [label] is null when Remote Config gives no button text; the banner then uses its own. */
data class AnnouncementLink(val url: String, val label: String?)
