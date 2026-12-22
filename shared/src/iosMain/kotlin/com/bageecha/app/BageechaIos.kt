package com.bageecha.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bageecha.BageechaApp
import com.bageecha.di.sharedModules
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
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/**
 * Entry points the Swift app calls: `BageechaIos.shared.start(auth:firestore:photos:speech:location:)`,
 * `mainViewController()` and `notificationTapped(identifier:)`.
 */
object BageechaIos {
    /** Starts the shared dependency graph once, with the Swift Firebase, camera, speech and location bridges. */
    fun start(
        auth: AuthBridge,
        firestore: FirestoreBridge,
        photos: PlantPhotoBridge,
        speech: SpeechBridge,
        location: LocationBridge,
    ) {
        if (KoinPlatform.getKoinOrNull() == null) {
            startKoin { modules(sharedModules(iosPlatformModule(auth, firestore, photos, speech, location))) }
        }
    }

    fun mainViewController(): UIViewController = ComposeUIViewController { BageechaApp() }

    /** A notification was tapped: a care reminder opens the Reminders tab. */
    fun notificationTapped(identifier: String) {
        if (identifier.startsWith(REMINDER_NOTIFICATION_PREFIX)) TabRequests.request(MainTab.Reminders)
    }
}
