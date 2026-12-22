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
import com.bageecha.ui.photo.IosPhotoShrinker
import com.bageecha.ui.photo.PhotoShrinker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_get_main_queue

/** iOS's pieces for the shared app, around the Swift Firebase bridges. */
fun iosPlatformModule(
    auth: AuthBridge,
    firestore: FirestoreBridge,
    photos: PlantPhotoBridge,
    speech: SpeechBridge,
    location: LocationBridge,
): Module = module {
    single { IosDocumentStore(firestore) }
    single<DocumentStore> { get<IosDocumentStore>() }
    single<SaveProblems> { get<IosDocumentStore>() }
    single<AuthRepository> { IosAuthRepository(auth) }
    single<KeyValueStore> { UserDefaultsStore() }
    single<NetworkMonitor> { IosNetworkMonitor() }
    single { photos }
    // Gemini, each call timed and reported (see AiTelemetry).
    single<PlantIdentifier> { MeasuredPlantIdentifier(IosPlantIdentifier(photos), get()) }
    single<PlantHealthChecker> { MeasuredPlantHealthChecker(IosPlantHealthChecker(photos), get()) }
    single<PlantChat> { MeasuredPlantChat(IosPlantChat(photos), get()) }
    single { speech }
    single { location }
    single<DeviceLocation> { IosDeviceLocation(location) }
    single<PhotoShrinker> { IosPhotoShrinker() }
    single<ReminderScheduler> { IosReminderScheduler() }
}

/** App settings in UserDefaults. */
private class UserDefaultsStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? = defaults.stringForKey(PREFIX + key)

    override fun putString(key: String, value: String) = defaults.setObject(value, forKey = PREFIX + key)

    private companion object {
        const val PREFIX = "bageecha."
    }
}

/** Online when the phone's network path is usable, from Apple's Network framework. */
private class IosNetworkMonitor : NetworkMonitor {
    private val online = MutableStateFlow(true)
    override val isOnline: StateFlow<Boolean> = online.asStateFlow()
    private val monitor = nw_path_monitor_create()

    init {
        nw_path_monitor_set_update_handler(monitor) { path ->
            online.value = nw_path_get_status(path) == nw_path_status_satisfied
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
    }
}
