package com.bageecha.core.privacy

import com.bageecha.testing.MemoryKeyValueStore
import com.bageecha.testing.RecordingAnalyticsTracker
import com.bageecha.testing.RecordingCrashReporter
import com.bageecha.testing.RecordingPerformanceMonitor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataSharingTest {
    private val store = MemoryKeyValueStore()
    private val analytics = RecordingAnalyticsTracker()
    private val crashes = RecordingCrashReporter()
    private val performance = RecordingPerformanceMonitor()
    private val consent = TelemetryConsent(analytics, crashes, performance)

    @Test
    fun bothAreOnUntilSwitchedOff() {
        assertEquals(
            DataSharing(usageData = true, crashReports = true),
            StoredDataSharingRepository(store, consent).sharing.value,
        )
    }

    @Test
    fun usageDataCoversAnalyticsAndPerformanceAndCrashReportsCoverCrashlytics() {
        val repository = StoredDataSharingRepository(store, consent)

        repository.setUsageData(false)
        assertEquals(false, analytics.collectionEnabled)
        assertEquals(false, performance.collectionEnabled)
        assertEquals(true, crashes.collectionEnabled)

        repository.setCrashReports(false)
        assertEquals(false, crashes.collectionEnabled)
    }

    @Test
    fun theChoiceIsKeptOnThePhone() {
        StoredDataSharingRepository(store, consent).setCrashReports(false)

        val again = StoredDataSharingRepository(store, consent).sharing.value
        assertFalse(again.crashReports)
        assertTrue(again.usageData)
    }
}
