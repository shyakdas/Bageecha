package com.bageecha.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bageecha.BageechaApp
import com.bageecha.di.sharedModules
import com.bageecha.platform.AuthBridge
import com.bageecha.platform.FirestoreBridge
import com.bageecha.platform.iosPlatformModule
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Entry points the Swift app calls: `BageechaIos.shared.start(auth:firestore:)` and `mainViewController()`. */
object BageechaIos {
    /** Starts the shared dependency graph once, with the Swift Firebase bridges. */
    fun start(auth: AuthBridge, firestore: FirestoreBridge) {
        if (KoinPlatform.getKoinOrNull() == null) {
            startKoin { modules(sharedModules(iosPlatformModule(auth, firestore))) }
        }
    }

    fun mainViewController(): UIViewController = ComposeUIViewController { BageechaApp() }
}
