package com.bageecha.core.firebase

import android.util.Log
import com.bageecha.core.config.FeatureFlag
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.config.RemoteNumber
import com.bageecha.core.config.RemoteText
import com.bageecha.core.experiments.Experiment
import com.bageecha.core.experiments.Experiments
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Reads [FeatureFlag]s, [RemoteNumber]s, [RemoteText]s and [Experiment] values from Firebase Remote
 * Config, with in-app defaults so the app behaves the same offline and on first launch.
 * [minimumFetchIntervalSeconds] is 0 in debug builds so console changes show up on the next launch,
 * and 12 hours in release.
 */
class FirebaseFeatureFlags(
    private val remoteConfig: FirebaseRemoteConfig,
    minimumFetchIntervalSeconds: Long,
) : FeatureFlags {
    init {
        remoteConfig.setConfigSettingsAsync(
            remoteConfigSettings { minimumFetchIntervalInSeconds = minimumFetchIntervalSeconds },
        )
        remoteConfig.setDefaultsAsync(
            FeatureFlag.defaults() + RemoteNumber.defaults() + RemoteText.defaults() + Experiments.defaults(),
        )
    }

    override fun isEnabled(flag: FeatureFlag): Boolean = remoteConfig.getBoolean(flag.key)

    override fun number(setting: RemoteNumber): Long = remoteConfig.getLong(setting.key)

    override fun text(setting: RemoteText): String = remoteConfig.getString(setting.key)

    override fun experimentValue(experiment: Experiment): String = remoteConfig.getString(experiment.key)

    /** Fetches and activates new values; a failure (offline, throttled) keeps the current ones. */
    override suspend fun refresh() {
        suspendCancellableCoroutine { continuation ->
            remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w(LOG_TAG, "Remote Config fetch failed; keeping current values", task.exception)
                }
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }

    private companion object {
        const val LOG_TAG = "FeatureFlags"
    }
}
