package com.bageecha.di

import com.bageecha.core.experiments.ExperimentAssignments
import com.bageecha.core.privacy.DataSharingRepository
import com.bageecha.core.privacy.StoredDataSharingRepository
import com.bageecha.core.privacy.TelemetryConsent
import com.bageecha.feature.addplant.presentation.AddPlantViewModel
import com.bageecha.feature.announcement.data.StoredDismissedAnnouncementRepository
import com.bageecha.feature.announcement.domain.DismissedAnnouncementRepository
import com.bageecha.feature.announcement.domain.ReadAnnouncementUseCase
import com.bageecha.feature.announcement.presentation.AnnouncementViewModel
import com.bageecha.feature.appupdate.domain.CheckForceUpdateUseCase
import com.bageecha.feature.appupdate.presentation.AppUpdateViewModel
import com.bageecha.feature.assistant.data.AiTelemetry
import com.bageecha.feature.auth.presentation.SignInViewModel
import com.bageecha.feature.auth.presentation.VerifyCodeViewModel
import com.bageecha.feature.bed.presentation.BedViewModel
import com.bageecha.feature.garden.data.FirestoreBedEditor
import com.bageecha.feature.garden.data.FirestoreGardenRepository
import com.bageecha.feature.garden.data.FirestorePlantEditor
import com.bageecha.feature.garden.data.FirestorePlantPhotoRepository
import com.bageecha.feature.garden.domain.BedEditor
import com.bageecha.feature.garden.domain.GardenRepository
import com.bageecha.feature.garden.domain.PlantEditor
import com.bageecha.feature.garden.domain.PlantPhotoRepository
import com.bageecha.feature.garden.presentation.GardenViewModel
import com.bageecha.feature.identify.data.PlantNamingQueue
import com.bageecha.feature.onboarding.presentation.WelcomeViewModel
import com.bageecha.feature.plant.presentation.PlantDetailViewModel
import com.bageecha.feature.plus.data.FirestorePlusRepository
import com.bageecha.feature.plus.domain.PlusRepository
import com.bageecha.feature.plus.presentation.PlusViewModel
import com.bageecha.feature.reminders.data.FirestoreReminderRepository
import com.bageecha.feature.reminders.data.ReminderNotifier
import com.bageecha.feature.reminders.data.ResourceReminderTexts
import com.bageecha.feature.reminders.domain.ReminderRepository
import com.bageecha.feature.reminders.domain.ReminderTexts
import com.bageecha.feature.reminders.presentation.RemindersViewModel
import com.bageecha.feature.review.data.StoredReviewHistoryRepository
import com.bageecha.feature.review.domain.AskForReviewUseCase
import com.bageecha.feature.review.domain.ReviewHistoryRepository
import com.bageecha.feature.review.domain.ReviewMoments
import com.bageecha.feature.scan.presentation.ScanViewModel
import com.bageecha.feature.settings.data.StoredSettingsRepository
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.settings.presentation.SettingsViewModel
import com.bageecha.feature.talk.presentation.TalkViewModel
import com.bageecha.feature.tips.data.StoredTipsRepository
import com.bageecha.feature.tips.domain.TipsRepository
import com.bageecha.feature.tips.presentation.TipsViewModel
import com.bageecha.feature.today.presentation.TodayViewModel
import com.bageecha.feature.weather.data.OpenMeteoWeatherRepository
import com.bageecha.feature.weather.domain.WeatherRepository
import com.bageecha.feature.weather.presentation.WeatherViewModel
import com.bageecha.ui.photo.PlantPhotos
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The shared repositories, on top of what each platform provides: its [com.bageecha.core.data.DocumentStore]
 * (Firestore), [com.bageecha.feature.auth.domain.AuthRepository] (Firebase Auth),
 * [com.bageecha.core.data.KeyValueStore], [com.bageecha.core.data.NetworkMonitor],
 * [com.bageecha.core.data.SaveProblems] and the Gemini pieces (Firebase AI Logic):
 * [com.bageecha.feature.identify.domain.PlantIdentifier],
 * [com.bageecha.feature.assistant.domain.PlantHealthChecker] and [com.bageecha.feature.assistant.domain.PlantChat],
 * [com.bageecha.feature.weather.domain.DeviceLocation], [com.bageecha.ui.photo.PhotoShrinker] and
 * [com.bageecha.feature.reminders.domain.ReminderScheduler];
 * and Firebase telemetry: [com.bageecha.core.analytics.AnalyticsTracker], [com.bageecha.core.crash.CrashReporter],
 * [com.bageecha.core.performance.PerformanceMonitor], [com.bageecha.core.config.FeatureFlags],
 * [com.bageecha.feature.appupdate.domain.InstalledAppInfo],
 * [com.bageecha.feature.appupdate.domain.SoftUpdateController] and
 * [com.bageecha.feature.review.domain.ReviewPrompter].
 *
 * [ReminderNotifier] starts with the app and keeps the phone's reminder notifications up to date;
 * [PlantNamingQueue] starts with it too and names, in the background, plants saved before the AI
 * had named them.
 */
val sharedDataModule = module {
    single<GardenRepository> { FirestoreGardenRepository(get(), get()) }
    single<BedEditor> { FirestoreBedEditor(get(), get()) }
    single<PlantPhotoRepository> { FirestorePlantPhotoRepository(get(), get()) }
    single<PlantEditor> { FirestorePlantEditor(get(), get()) }
    single<ReminderRepository> { FirestoreReminderRepository(get(), get()) }
    single<PlusRepository> { FirestorePlusRepository(get(), get()) }
    single<SettingsRepository> { StoredSettingsRepository(get()) }
    single<TipsRepository> { StoredTipsRepository(get()) }
    single<WeatherRepository> { OpenMeteoWeatherRepository(HttpClient(), get()) }
    single<ReminderTexts> { ResourceReminderTexts() }
    single(createdAtStart = true) {
        ReminderNotifier(get(), get(), get(), get(), get()).also { notifier ->
            notifier.start(CoroutineScope(SupervisorJob() + Dispatchers.Default))
        }
    }
    single(createdAtStart = true) {
        PlantNamingQueue(get(), get(), getOrNull(), get(), get()).also { queue ->
            queue.start(CoroutineScope(SupervisorJob() + Dispatchers.Default))
        }
    }

    // Firebase telemetry and remote settings on top of the platform's own trackers.
    single { TelemetryConsent(get(), get(), get()) }
    single<DataSharingRepository> { StoredDataSharingRepository(get(), get()) }
    single { ExperimentAssignments(get(), get()) }
    single { AiTelemetry(get(), get(), get()) }
    single { CheckForceUpdateUseCase(get(), get()) }
    single { ReadAnnouncementUseCase(get()) }
    single<DismissedAnnouncementRepository> { StoredDismissedAnnouncementRepository(get()) }
    single<ReviewHistoryRepository> { StoredReviewHistoryRepository(get()) }
    single<ReviewMoments> { AskForReviewUseCase(get(), get(), get(), get(), get()) }
}

val sharedUiModule = module {
    single { PlantPhotos(get()) }
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::SignInViewModel)
    viewModel { (phoneNumber: String) -> VerifyCodeViewModel(phoneNumber, get(), get()) }
    viewModel { TodayViewModel(get(), get(), get(), analytics = get(), reviewMoments = get()) }
    viewModel { ScanViewModel(get(), get(), get(), get(), get(), editor = get()) }
    viewModel { (plantId: String) ->
        PlantDetailViewModel(
            plantId,
            get(),
            get(),
            get(),
            analytics = get(),
            editor = get(),
            checker = getOrNull(),
            settings = get(),
        )
    }
    viewModel { (bedId: String) -> BedViewModel(bedId, get(), get(), get()) }
    viewModel { (plantId: String, questions: List<String>) ->
        TalkViewModel(plantId, get(), get(), get(), questions, analytics = get())
    }
    viewModel { RemindersViewModel(get(), get(), analytics = get()) }
    viewModelOf(::GardenViewModel)
    viewModel { AddPlantViewModel(get(), getOrNull(), get(), get(), get(), analytics = get(), naming = get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::PlusViewModel)
    viewModel { WeatherViewModel(get(), get(), get(), analytics = get()) }
    viewModel { TipsViewModel(get(), get(), get(), get()) }
    viewModel { AppUpdateViewModel(get(), get(), get(), get()) }
    viewModel { AnnouncementViewModel(get(), get(), get(), get()) }
}

/** Everything the app needs, given the platform's own module. */
fun sharedModules(platformModule: Module): List<Module> = listOf(platformModule, sharedDataModule, sharedUiModule)
