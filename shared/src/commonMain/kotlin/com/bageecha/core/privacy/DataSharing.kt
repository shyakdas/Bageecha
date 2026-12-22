package com.bageecha.core.privacy

import com.bageecha.core.data.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * What the gardener lets Bageecha send: [usageData] covers Analytics and Performance Monitoring,
 * [crashReports] covers Crashlytics. Both are on until switched off in Settings > Privacy.
 */
data class DataSharing(
    val usageData: Boolean = true,
    val crashReports: Boolean = true,
)

/** The privacy switches, kept on this phone. */
interface DataSharingRepository {
    val sharing: StateFlow<DataSharing>

    fun setUsageData(enabled: Boolean)

    fun setCrashReports(enabled: Boolean)
}

/**
 * [DataSharingRepository] in the phone's own settings store, so the choice is there before sign-in.
 * Each change goes straight to Firebase through [consent].
 */
class StoredDataSharingRepository(
    private val store: KeyValueStore,
    private val consent: TelemetryConsent,
) : DataSharingRepository {
    private val state = MutableStateFlow(load())
    override val sharing: StateFlow<DataSharing> = state.asStateFlow()

    override fun setUsageData(enabled: Boolean) {
        store.putString(KEY_USAGE_DATA, enabled.toString())
        state.update { it.copy(usageData = enabled) }
        consent.apply(state.value)
    }

    override fun setCrashReports(enabled: Boolean) {
        store.putString(KEY_CRASH_REPORTS, enabled.toString())
        state.update { it.copy(crashReports = enabled) }
        consent.apply(state.value)
    }

    private fun load(): DataSharing {
        val defaults = DataSharing()
        return DataSharing(
            usageData = store.getString(KEY_USAGE_DATA)?.toBooleanStrictOrNull() ?: defaults.usageData,
            crashReports = store.getString(KEY_CRASH_REPORTS)?.toBooleanStrictOrNull() ?: defaults.crashReports,
        )
    }

    private companion object {
        const val KEY_USAGE_DATA = "share_usage_data"
        const val KEY_CRASH_REPORTS = "share_crash_reports"
    }
}

/** Keeps the switches in memory only. The default in ViewModels, for tests and previews. */
class InMemoryDataSharingRepository(initial: DataSharing = DataSharing()) : DataSharingRepository {
    private val state = MutableStateFlow(initial)
    override val sharing: StateFlow<DataSharing> = state.asStateFlow()

    override fun setUsageData(enabled: Boolean) = state.update { it.copy(usageData = enabled) }

    override fun setCrashReports(enabled: Boolean) = state.update { it.copy(crashReports = enabled) }
}
