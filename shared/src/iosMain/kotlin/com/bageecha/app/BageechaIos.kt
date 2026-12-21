package com.bageecha.app

import androidx.compose.ui.window.ComposeUIViewController
import com.bageecha.BageechaApp
import com.bageecha.di.sharedModules
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Entry points the Swift app calls: `BageechaIos.shared.start()` and `mainViewController()`. */
object BageechaIos {
    /** Starts the shared dependency graph once. */
    fun start() {
        if (KoinPlatform.getKoinOrNull() == null) {
            startKoin { modules(sharedModules) }
        }
    }

    fun mainViewController(): UIViewController = ComposeUIViewController { BageechaApp() }
}
