package com.bageecha.feature.announcement.domain

import kotlinx.coroutines.flow.StateFlow

/** Remembers the last announcement the gardener closed, so it stays hidden on later launches. */
interface DismissedAnnouncementRepository {
    val dismissedId: StateFlow<String?>

    fun dismiss(id: String)
}
