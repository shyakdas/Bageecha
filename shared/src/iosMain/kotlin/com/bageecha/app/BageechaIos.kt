package com.bageecha.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bageecha.BageechaApp
import com.bageecha.core.analytics.AnalyticsTracker
import com.bageecha.core.analytics.BreadcrumbAnalyticsTracker
import com.bageecha.core.analytics.NoOpAnalyticsTracker
import com.bageecha.core.config.DefaultFeatureFlags
import com.bageecha.core.config.FeatureFlags
import com.bageecha.core.crash.CrashKeys
import com.bageecha.core.crash.CrashReporter
import com.bageecha.core.crash.NoOpCrashReporter
import com.bageecha.core.firebase.IosFeatureFlags
import com.bageecha.core.firebase.IosFirebaseTelemetry
import com.bageecha.core.performance.NoOpPerformanceMonitor
import com.bageecha.core.performance.PerformanceMonitor
import com.bageecha.di.sharedModules
import com.bageecha.feature.appupdate.data.RemoteConfigSoftUpdateController
import com.bageecha.feature.appupdate.domain.InstalledAppInfo
import com.bageecha.feature.appupdate.domain.SoftUpdateController
import com.bageecha.feature.pushmessages.domain.PushMessages
import com.bageecha.feature.review.IosReviewPrompter
import com.bageecha.feature.review.domain.ReviewPrompter
import com.bageecha.navigation.MainTab
import com.bageecha.navigation.TabRequests
import com.bageecha.platform.AuthBridge
import com.bageecha.platform.FirestoreBridge
import com.bageecha.platform.LocationBridge
import com.bageecha.platform.PlantPhotoBridge
import com.bageecha.platform.REMINDER_NOTIFICATION_PREFIX
import com.bageecha.platform.SpeechBridge
import com.bageecha.platform.iosPlatformModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlin.native.setUnhandledExceptionHook

/**
 * Entry points the Swift app calls: `BageechaIos.shared.start(auth:firestore:photos:speech:location:telemetry:)`,
 * `mainViewController()`, `notificationTapped(identifier:)` and `openFromPush(open:)`.
 */
@Suppress("TooManyFunctions") // The one facade Swift sees; each function is a separate entry point.
object BageechaIos {
    /**
     * Starts the shared dependency graph once, with the Swift Firebase, camera, speech and location
     * bridges. [telemetry] is null when the build has no GoogleService-Info.plist (CI, fresh clones):
     * events, crash reports, traces and remote settings are then no-ops and defaults.
     */
    @Suppress("LongParameterList") // One bridge per Swift framework; Swift calls this once.
    fun start(
        auth: AuthBridge,
        firestore: FirestoreBridge,
        photos: PlantPhotoBridge,
        speech: SpeechBridge,
        location: LocationBridge,
        telemetry: IosFirebaseTelemetry?,
    ) {
        if (KoinPlatform.getKoinOrNull() != null) return
        telemetry?.crashReporter?.let { crashReporter ->
            reportUncaughtKotlinExceptions(crashReporter)
            setVersionKeys(crashReporter)
        }
        startKoin {
            modules(
                sharedModules(iosPlatformModule(auth, firestore, photos, speech, location)) +
                    telemetryModule(telemetry) +
                    storeModule(),
            )
        }
    }

    fun mainViewController(): UIViewController = ComposeUIViewController { BageechaApp() }

    /** A notification was tapped: a care reminder opens the Reminders tab. */
    fun notificationTapped(identifier: String) {
        if (identifier.startsWith(REMINDER_NOTIFICATION_PREFIX)) TabRequests.request(MainTab.Reminders)
    }

    /** A tapped push message's "open" value (see [PushMessages]), from the Swift notification delegate. */
    fun openFromPush(open: String?) = PushMessages.open(open)

    /** userInfo key a push message names its screen under. */
    val pushOpenKey: String = PushMessages.OPEN_KEY

    /** The topic every install subscribes to. */
    val pushTopic: String = PushMessages.UPDATES_TOPIC

    /** The Kotlin class name of [throwable], for Crashlytics on iOS. */
    fun throwableTypeName(throwable: Throwable): String = throwable::class.simpleName ?: "KotlinException"

    /** The Kotlin stack of [throwable], one frame per entry, for Crashlytics on iOS. */
    fun throwableStackFrames(throwable: Throwable): List<String> =
        throwable.stackTraceToString().lines().map { it.trim() }.filter { it.isNotEmpty() }

    private fun telemetryModule(telemetry: IosFirebaseTelemetry?): Module = module {
        if (telemetry != null) {
            single<CrashReporter> { telemetry.crashReporter }
            single<AnalyticsTracker> { BreadcrumbAnalyticsTracker(telemetry.analytics, telemetry.crashReporter) }
            single<PerformanceMonitor> { telemetry.performanceMonitor }
            single<FeatureFlags> { IosFeatureFlags(telemetry.flagReader) }
        } else {
            single<CrashReporter> { NoOpCrashReporter }
            single<AnalyticsTracker> { NoOpAnalyticsTracker }
            single<PerformanceMonitor> { NoOpPerformanceMonitor }
            single<FeatureFlags> { DefaultFeatureFlags }
        }
    }

    /** The App Store side: this build's version, the "new version" banner and StoreKit's rating sheet. */
    private fun storeModule(): Module = module {
        val version = bundleVersion()
        single { InstalledAppInfo.ios(versionName = version.first, versionCode = version.second) }
        single<SoftUpdateController> {
            RemoteConfigSoftUpdateController(featureFlags = get(), installedVersionCode = version.second)
        }
        single<ReviewPrompter> { IosReviewPrompter() }
    }

    /** Every Crashlytics report says which build it came from, as on Android. */
    @OptIn(ExperimentalNativeApi::class)
    private fun setVersionKeys(crashReporter: CrashReporter) {
        val (name, code) = bundleVersion()
        crashReporter.setCustomKey(CrashKeys.VERSION_NAME, name)
        crashReporter.setCustomKey(CrashKeys.VERSION_CODE, code.toString())
        crashReporter.setCustomKey(CrashKeys.BUILD_TYPE, if (Platform.isDebugBinary) "debug" else "release")
    }

    /**
     * A Kotlin exception nobody catches ends the app with a native crash whose stack shows only
     * Kotlin runtime frames. Recording it first gives Crashlytics the Kotlin type, message and stack.
     */
    @OptIn(ExperimentalNativeApi::class)
    private fun reportUncaughtKotlinExceptions(crashReporter: CrashReporter) {
        var previousHook: ((Throwable) -> Unit)? = null
        previousHook = setUnhandledExceptionHook { throwable ->
            crashReporter.log("Uncaught Kotlin exception")
            crashReporter.recordNonFatal(throwable)
            previousHook?.invoke(throwable)
        }
    }

    /** CFBundleShortVersionString and CFBundleVersion. */
    private fun bundleVersion(): Pair<String, Int> {
        val info = NSBundle.mainBundle.infoDictionary.orEmpty()
        return Pair(
            info["CFBundleShortVersionString"] as? String ?: "1.0",
            (info["CFBundleVersion"] as? String)?.toIntOrNull() ?: 1,
        )
    }
}
