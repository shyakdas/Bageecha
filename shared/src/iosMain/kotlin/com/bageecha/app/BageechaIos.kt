package com.bageecha.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bageecha.BageechaApp
import com.bageecha.di.sharedModules
import com.bageecha.platform.AuthBridge
import com.bageecha.platform.FirestoreBridge
import com.bageecha.platform.LocationBridge
import com.bageecha.platform.PlantPhotoBridge
import com.bageecha.platform.SpeechBridge
import com.bageecha.platform.iosPlatformModule
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/**
 * Entry points the Swift app calls: `BageechaIos.shared.start(auth:firestore:photos:speech:location:)` and
 * `mainViewController()`.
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
}
