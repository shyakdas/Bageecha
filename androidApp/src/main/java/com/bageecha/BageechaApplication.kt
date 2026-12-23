package com.bageecha

import android.app.Application
import com.bageecha.core.crash.CrashKeys
import com.bageecha.core.crash.CrashReporter
import com.bageecha.di.appModules
import com.bageecha.di.sharedModules
import com.bageecha.feature.pushmessages.PushNotificationPublisher
import com.bageecha.feature.pushmessages.PushTopicSubscriber
import com.bageecha.platform.androidPlatformModule
import com.google.firebase.messaging.FirebaseMessaging
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class BageechaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installAppCheck(this)
        installE2eTesting()
        startKoin {
            androidContext(this@BageechaApplication)
            modules(sharedModules(androidPlatformModule) + appModules)
        }
        // Every crash and caught error carries the build it came from.
        get<CrashReporter>().apply {
            setCustomKey(CrashKeys.VERSION_NAME, BuildConfig.VERSION_NAME)
            setCustomKey(CrashKeys.VERSION_CODE, BuildConfig.VERSION_CODE.toString())
            setCustomKey(CrashKeys.BUILD_TYPE, BuildConfig.BUILD_TYPE)
        }
        // Push messages for news and update notes: the channel Firebase shows them on, and the topic
        // they go to. Placeholder builds have messaging's auto-init off, so they never subscribe.
        PushNotificationPublisher(this).createChannel()
        if (BuildConfig.FIREBASE_CONFIGURED) PushTopicSubscriber(FirebaseMessaging::getInstance).subscribe()
    }
}
