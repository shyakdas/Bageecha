package com.bageecha.feature.announcement

import com.bageecha.core.config.RemoteText
import com.bageecha.feature.announcement.data.StoredDismissedAnnouncementRepository
import com.bageecha.feature.announcement.domain.AnnouncementLevel
import com.bageecha.feature.announcement.domain.AnnouncementLink
import com.bageecha.feature.announcement.domain.ReadAnnouncementUseCase
import com.bageecha.feature.announcement.presentation.AnnouncementViewModel
import com.bageecha.testing.FakeFeatureFlags
import com.bageecha.testing.MainDispatcherTest
import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.RecordingAnalyticsTracker
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AnnouncementTest : MainDispatcherTest() {
    private fun flags(vararg values: Pair<RemoteText, String>) = FakeFeatureFlags(texts = mutableMapOf(*values))

    @Test
    fun nothingShowsWithoutAnIdAndAMessage() {
        assertNull(ReadAnnouncementUseCase(flags(RemoteText.AnnouncementMessage to "Hello"))())
        assertNull(ReadAnnouncementUseCase(flags(RemoteText.AnnouncementId to "a1"))())
    }

    @Test
    fun readsTheLevelAndKeepsOnlyHttpsLinks() {
        val warning = ReadAnnouncementUseCase(
            flags(
                RemoteText.AnnouncementId to "outage-1",
                RemoteText.AnnouncementMessage to "Sync is slow today.",
                RemoteText.AnnouncementLevel to "WARNING",
                RemoteText.AnnouncementLinkUrl to "https://example.com/status",
            ),
        )()
        assertEquals(AnnouncementLevel.Warning, warning?.level)
        assertEquals(AnnouncementLink("https://example.com/status", label = null), warning?.link)

        val plainLink = ReadAnnouncementUseCase(
            flags(
                RemoteText.AnnouncementId to "news-1",
                RemoteText.AnnouncementMessage to "New tips.",
                RemoteText.AnnouncementLinkUrl to "http://example.com",
            ),
        )()
        assertEquals(AnnouncementLevel.Info, plainLink?.level)
        assertNull(plainLink?.link)
    }

    @Test
    fun aClosedAnnouncementStaysHidden() = runTest(dispatcher) {
        val flags = flags(RemoteText.AnnouncementId to "news-1", RemoteText.AnnouncementMessage to "New tips.")
        val store = MemoryKeyValueStore()
        val analytics = RecordingAnalyticsTracker()
        val viewModel = AnnouncementViewModel(
            ReadAnnouncementUseCase(flags),
            flags,
            StoredDismissedAnnouncementRepository(store),
            analytics,
        )
        advanceUntilIdle()
        val shown = viewModel.announcement.value ?: error("no announcement")

        viewModel.onShown(shown)
        viewModel.onShown(shown)
        viewModel.onDismiss(shown)
        advanceUntilIdle()

        assertNull(viewModel.announcement.value)
        assertEquals(listOf("announcement_shown", "announcement_dismissed"), analytics.names)
        assertEquals("news-1", StoredDismissedAnnouncementRepository(store).dismissedId.value)
    }
}
