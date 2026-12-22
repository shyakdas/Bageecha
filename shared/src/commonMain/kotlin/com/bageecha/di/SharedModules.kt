package com.bageecha.di

import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.auth.presentation.SignInViewModel
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import com.bageecha.feature.bed.presentation.BedViewModel
import com.bageecha.feature.garden.data.FirestoreGardenRepository
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.presentation.GardenViewModel
import com.bageecha.feature.onboarding.presentation.WelcomeViewModel
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.feature.plus.data.FirestorePlusRepository
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.presentation.PlusViewModel
import com.bageecha.feature.reminders.data.FirestoreReminderRepository
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.feature.today.presentation.TodayViewModel
import com.bageecha.feature.weather.data.OpenMeteoWeatherRepository
import com.bageecha.feature.weather.domain.WeatherRepository
import com.bageecha.feature.weather.presentation.WeatherViewModel
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The shared repositories, on top of what each platform provides: its [com.bageecha.core.data.DocumentStore]
 * (Firestore), [com.bageecha.feature.auth.domain.AuthRepository] (Firebase Auth),
 * [com.bageecha.core.data.KeyValueStore], [com.bageecha.core.data.NetworkMonitor],
 * [com.bageecha.core.data.SaveProblems] and [com.bageecha.feature.weather.domain.DeviceLocation].
 */
val sharedDataModule = module {
    single<GardenRepository> { FirestoreGardenRepository(get(), get()) }
    single<ReminderRepository> { FirestoreReminderRepository(get(), get()) }
    single<PlusRepository> { FirestorePlusRepository(get(), get()) }
    single<SettingsRepository> { StoredSettingsRepository(get()) }
    single<WeatherRepository> { OpenMeteoWeatherRepository(HttpClient(), get()) }
}

val sharedUiModule = module {
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::SignInViewModel)
    viewModel { (phoneNumber: String) -> VerifyCodeViewModel(phoneNumber, get()) }
    viewModel { TodayViewModel(get(), get(), get()) }
    // No plant helper is bound until the on-phone model ships; the AI screens then say it's coming.
    viewModel { ScanViewModel(getOrNull()) }
    viewModel { (plantId: String) -> PlantDetailViewModel(plantId, get()) }
    viewModel { (bedId: String) -> BedViewModel(bedId, get()) }
    viewModel { (plantId: String, questions: List<String>) ->
        TalkViewModel(plantId, getOrNull(), get(), questions)
    }
    viewModel { RemindersViewModel(get(), get()) }
    viewModelOf(::GardenViewModel)
    viewModel { AddPlantViewModel(get(), getOrNull(), get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::PlusViewModel)
    viewModel { WeatherViewModel(get(), get(), get()) }
}

/** Everything the app needs, given the platform's own module. */
fun sharedModules(platformModule: Module): List<Module> = listOf(platformModule, sharedDataModule, sharedUiModule)
