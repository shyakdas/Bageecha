package com.bageecha

import android.app.Application
import com.bageecha.di.sharedModules
import com.bageecha.platform.androidPlatformModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class BageechaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installAppCheck()
        startKoin {
            androidContext(this@BageechaApplication)
            modules(sharedModules(androidPlatformModule))
        }
    }
}
