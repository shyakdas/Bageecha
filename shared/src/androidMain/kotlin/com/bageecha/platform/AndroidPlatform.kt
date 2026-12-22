package com.bageecha.platform

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.KeyValueStore
import com.bageecha.core.data.NetworkMonitor
import com.bageecha.core.data.SaveProblems
import com.bageecha.feature.assistant.data.MeasuredPlantChat
import com.bageecha.feature.assistant.data.MeasuredPlantHealthChecker
import com.bageecha.feature.assistant.data.MeasuredPlantIdentifier
import com.bageecha.feature.assistant.domain.PlantChat
import com.bageecha.feature.assistant.domain.PlantHealthChecker
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.identify.domain.PlantIdentifier
import com.bageecha.feature.reminders.domain.ReminderScheduler
import com.bageecha.feature.weather.domain.DeviceLocation
import com.bageecha.platform.reminders.AndroidReminderScheduler
import com.bageecha.ui.photo.AndroidPhotoShrinker
import com.bageecha.ui.photo.PhotoShrinker
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Android's Firebase (Auth, Firestore, AI Logic), settings, network, location, photo and reminder
 * notification pieces for the shared app.
 */
val androidPlatformModule: Module = module {
    single(createdAtStart = true) { ActivityTracker(androidApplication()) }
    single { FirestoreDocumentStore(androidContext()) }
    single<DocumentStore> { get<FirestoreDocumentStore>() }
    single<SaveProblems> { get<FirestoreDocumentStore>() }
    single<AuthRepository> { FirebaseAuthRepository(androidContext(), get()) }
    single<KeyValueStore> { PreferencesStore(androidContext()) }
    single<NetworkMonitor> { AndroidNetworkMonitor(androidContext()) }
    // Gemini, each call timed and reported (see AiTelemetry).
    single<PlantIdentifier> { MeasuredPlantIdentifier(FirebasePlantIdentifier(), get()) }
    single<PlantHealthChecker> { MeasuredPlantHealthChecker(FirebasePlantHealthChecker(), get()) }
    single<PlantChat> { MeasuredPlantChat(FirebasePlantChat(), get()) }
    single<DeviceLocation> { AndroidDeviceLocation(androidContext()) }
    single<PhotoShrinker> { AndroidPhotoShrinker() }
    single<ReminderScheduler> { AndroidReminderScheduler(androidContext()) }
}
