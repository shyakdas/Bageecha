package com.bageecha.di

import com.bageecha.BuildConfig
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.BreadcrumbAnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.config.DefaultFeatureFlags
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.crash.NoOpCrashReporter
import com.bageecha.core.firebase.FirebaseAnalyticsTracker
import com.bageecha.core.firebase.FirebaseCrashReporter
import com.bageecha.core.firebase.FirebaseFeatureFlags
import com.bageecha.core.firebase.FirebasePerformanceMonitor
import com.bageecha.core.performance.NoOpPerformanceMonitor
import com.bageecha.core.performance.PerformanceMonitor
import com.bageecha.feature.appupdate.PlayInAppUpdateController
import com.bageecha.feature.appupdate.domain.InstalledAppInfo
import com.bageecha.feature.appupdate.domain.SoftUpdateController
import com.bageecha.feature.review.PlayReviewPrompter
import com.bageecha.feature.review.domain.ReviewPrompter
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/** Remote Config refetch interval: every launch in debug builds, twice a day in release. */
private const val RELEASE_REMOTE_CONFIG_FETCH_SECONDS = 12L * 60 * 60

/**
 * Firebase Analytics, Crashlytics, Performance Monitoring and Remote Config. Builds with the
 * placeholder google-services.json (forks, fresh clones, the CI emulator) get the no-op versions,
 * so they never call a Firebase project that doesn't exist.
 */
internal val firebaseModule: Module = module {
    if (BuildConfig.FIREBASE_CONFIGURED) {
        single<CrashReporter> { FirebaseCrashReporter(FirebaseCrashlytics.getInstance()) }
        // Every event and screen view goes through BreadcrumbAnalyticsTracker, which also gives
        // Crashlytics the current screen and last event.
        single<AnalyticsTracker> {
            BreadcrumbAnalyticsTracker(
                delegate = FirebaseAnalyticsTracker(FirebaseAnalytics.getInstance(androidContext())),
                crashReporter = get(),
            )
        }
        single<PerformanceMonitor> { FirebasePerformanceMonitor(FirebasePerformance.getInstance()) }
        single<FeatureFlags> {
            FirebaseFeatureFlags(
                remoteConfig = FirebaseRemoteConfig.getInstance(),
                minimumFetchIntervalSeconds = if (BuildConfig.DEBUG) 0L else RELEASE_REMOTE_CONFIG_FETCH_SECONDS,
            )
        }
    } else {
        single<CrashReporter> { NoOpCrashReporter }
        single<AnalyticsTracker> { NoOpAnalyticsTracker }
        single<PerformanceMonitor> { NoOpPerformanceMonitor }
        single<FeatureFlags> { DefaultFeatureFlags }
    }
}

/** Google Play's in-app updates and in-app review, and what this build is. */
internal val playModule: Module = module {
    single { InstalledAppInfo.android(versionName = BuildConfig.VERSION_NAME, versionCode = BuildConfig.VERSION_CODE) }
    single { PlayInAppUpdateController(AppUpdateManagerFactory.create(androidContext())) }
    single<SoftUpdateController> { get<PlayInAppUpdateController>() }
    single { PlayReviewPrompter(ReviewManagerFactory.create(androidContext())) }
    single<ReviewPrompter> { get<PlayReviewPrompter>() }
}

/** The Android app's own modules, on top of the shared ones. */
val appModules: List<Module> = listOf(firebaseModule, playModule)
