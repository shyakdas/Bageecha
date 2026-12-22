package com.bageecha.platform

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Sends changes saved while offline. WorkManager runs it once the phone is online, also when the
 * app is closed: opening Firestore picks up the writes waiting on the phone, and this waits until
 * the cloud has them all.
 */
class SyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val synced = withTimeoutOrNull(SYNC_TIMEOUT_MILLIS) {
            runCatching { FirebaseFirestore.getInstance().waitForPendingWrites().await() }.isSuccess
        }
        return if (synced == true) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "bageecha-sync"
        private const val SYNC_TIMEOUT_MILLIS = 60_000L

        /** One sync job at a time; it waits for a network connection. */
        fun schedule(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
