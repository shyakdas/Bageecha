package com.bageecha.feature.announcement.data

import com.bageecha.core.data.KeyValueStore
import com.bageecha.feature.announcement.domain.DismissedAnnouncementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps the id of the last closed announcement in the phone's own settings store. */
class StoredDismissedAnnouncementRepository(
    private val store: KeyValueStore,
) : DismissedAnnouncementRepository {
    private val state = MutableStateFlow(store.getString(KEY_DISMISSED_ID))
    override val dismissedId: StateFlow<String?> = state.asStateFlow()

    override fun dismiss(id: String) {
        store.putString(KEY_DISMISSED_ID, id)
        state.value = id
    }

    private companion object {
        const val KEY_DISMISSED_ID = "announcement_dismissed_id"
    }
}
