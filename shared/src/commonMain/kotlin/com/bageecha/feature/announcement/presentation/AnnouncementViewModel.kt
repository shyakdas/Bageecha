package com.bageecha.feature.announcement.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bageecha.core.analytics.AnalyticsEvent
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.config.FeatureFlags
import com.bageecha.feature.announcement.domain.Announcement
import com.bageecha.feature.announcement.domain.DismissedAnnouncementRepository
import com.bageecha.feature.announcement.domain.ReadAnnouncementUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Drives the announcement banner: shows what Remote Config holds (first the values already on the
 * phone, then fresh ones), unless the gardener closed that announcement before.
 */
class AnnouncementViewModel(
    private val readAnnouncement: ReadAnnouncementUseCase,
    private val featureFlags: FeatureFlags,
    private val repository: DismissedAnnouncementRepository,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val current = MutableStateFlow(readAnnouncement())
    private var shownId: String? = null

    val announcement: StateFlow<Announcement?> =
        combine(current, repository.dismissedId) { announcement, dismissedId ->
            announcement?.takeIf { it.id != dismissedId }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    init {
        viewModelScope.launch {
            refreshRemoteSettings()
            current.value = readAnnouncement()
        }
    }

    /** Called when the banner appears; logged once per announcement and launch. */
    fun onShown(announcement: Announcement) {
        if (shownId == announcement.id) return
        shownId = announcement.id
        analytics.logEvent(AnalyticsEvent.AnnouncementShown(announcement.id))
    }

    fun onLinkOpened(announcement: Announcement) {
        analytics.logEvent(AnalyticsEvent.AnnouncementLinkOpened(announcement.id))
    }

    fun onDismiss(announcement: Announcement) {
        analytics.logEvent(AnalyticsEvent.AnnouncementDismissed(announcement.id))
        repository.dismiss(announcement.id)
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun refreshRemoteSettings() {
        try {
            featureFlags.refresh()
        } catch (exception: CancellationException) {
            throw exception
        } catch (expected: Exception) {
            // Offline or throttled: the values already on the phone stay in use.
        }
    }
}
