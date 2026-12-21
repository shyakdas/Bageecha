package com.bageecha.di

import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.assistant.data.FakeCareAssistant
import com.bageecha.feature.assistant.domain.CareAssistant
import com.bageecha.feature.auth.data.FakeAuthRepository
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.auth.presentation.SignInViewModel
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import com.bageecha.feature.garden.data.FakeGardenRepository
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.presentation.GardenViewModel
import com.bageecha.feature.onboarding.presentation.WelcomeViewModel
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.feature.plus.data.FakePlusRepository
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.presentation.PlusViewModel
import com.bageecha.feature.reminders.data.FakeReminderRepository
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.feature.settings.data.InMemorySettingsRepository
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.feature.today.data.FakeWeatherRepository
import com.bageecha.feature.today.domain.WeatherRepository
import com.bageecha.feature.today.presentation.TodayViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Data for the UI build: every repository is an in-memory fake behind its domain interface. When
 * the backend lands, only these bindings change.
 */
val sharedDataModule = module {
    single<GardenRepository> { FakeGardenRepository() }
    single<ReminderRepository> { FakeReminderRepository() }
    single<CareAssistant> { FakeCareAssistant() }
    single<AuthRepository> { FakeAuthRepository() }
    single<SettingsRepository> { InMemorySettingsRepository() }
    single<PlusRepository> { FakePlusRepository() }
    single<WeatherRepository> { FakeWeatherRepository() }
}

val sharedUiModule = module {
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::SignInViewModel)
    viewModel { (phoneNumber: String) -> VerifyCodeViewModel(phoneNumber, get()) }
    viewModel { TodayViewModel(get(), get(), get()) }
    viewModelOf(::ScanViewModel)
    viewModel { (plantId: String) -> PlantDetailViewModel(plantId, get()) }
    viewModel { (plantId: String, question: String, answer: String) ->
        TalkViewModel(plantId, get(), get(), question, answer)
    }
    viewModel { RemindersViewModel(get()) }
    viewModelOf(::GardenViewModel)
    viewModel { AddPlantViewModel(get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::PlusViewModel)
}

val sharedModules = listOf(sharedDataModule, sharedUiModule)
