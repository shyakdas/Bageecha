package com.bageecha.screens

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.bageecha.feature.addplant.presentation.AddPlantUiState
import com.bageecha.feature.addplant.presentation.NameGuess
import com.bageecha.feature.addplant.presentation.PhotoStep
import com.bageecha.feature.addplant.presentation.screen.AddPlantActions
import com.bageecha.feature.addplant.presentation.screen.AddPlantScreen
import com.bageecha.feature.assistant.data.FakeCareAssistant
import com.bageecha.feature.assistant.domain.ScanMode
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.presentation.SignInUiState
import com.bageecha.feature.auth.presentation.VerifyCodeUiState
import com.bageecha.feature.auth.presentation.screen.SignInScreen
import com.bageecha.feature.auth.presentation.screen.VerifyCodeScreen
import com.bageecha.feature.garden.data.SampleGarden
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.GardenStats
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.garden.presentation.GardenUiState
import com.bageecha.feature.garden.presentation.screen.GardenScreen
import com.bageecha.feature.onboarding.presentation.WelcomeUiState
import com.bageecha.feature.onboarding.presentation.screen.WelcomeScreen
import com.bageecha.feature.plant.presentation.PlantDetailUiState
import com.bageecha.feature.plant.presentation.screen.PlantDetailScreen
import com.bageecha.feature.plus.domain.PlusStatus
import com.bageecha.feature.plus.presentation.PlusUiState
import com.bageecha.feature.plus.presentation.screen.PlusScreen
import com.bageecha.feature.reminders.data.FakeReminderRepository
import com.bageecha.feature.reminders.presentation.RemindersUiState
import com.bageecha.feature.reminders.presentation.screen.RemindersScreen
import com.bageecha.feature.scan.presentation.ScanUiState
import com.bageecha.feature.scan.presentation.screen.ScanScreen
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.screen.SettingsActions
import com.bageecha.feature.settings.presentation.screen.SettingsScreen
import com.bageecha.feature.talk.presentation.ChatMessage
import com.bageecha.feature.talk.presentation.TalkUiState
import com.bageecha.feature.talk.presentation.screen.TalkScreen
import com.bageecha.feature.today.domain.WeatherTip
import com.bageecha.feature.today.presentation.ActionTab
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayUiState
import com.bageecha.feature.today.presentation.screen.TodayScreen
import com.bageecha.testing.stillSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test

/** One still of every screen on the sample data, for review and to catch layout changes. */
class ScreensScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val day = LocalDate(2026, 12, 21)

    @Test
    fun welcome() = paparazzi.stillSnapshot {
        WelcomeScreen(WelcomeUiState(), onLanguagePicked = {}, onGetStarted = {})
    }

    @Test
    fun signIn() = paparazzi.stillSnapshot {
        SignInScreen(SignInUiState(phoneNumber = "9876543210"), {}, {}, {}, {})
    }

    @Test
    fun verifyCode() = paparazzi.stillSnapshot {
        VerifyCodeScreen(VerifyCodeUiState(phoneNumber = "9876543210", code = "482", secondsLeft = 18), {
        }, {}, {}, {}, {})
    }

    @Test
    fun today() = paparazzi.stillSnapshot {
        val tasks = SampleGarden.tasks
        TodayScreen(
            state = TodayUiState(
                now = LocalDateTime(day, LocalTime(18, 30)),
                greeting = Greeting.Evening,
                weather = WeatherTip(31, "Dry today. Water before 10 AM tomorrow."),
                doneCount = tasks.count { it.isDone },
                totalCount = tasks.size,
                tabs = CareAction.entries.map { action ->
                    ActionTab(
                        action,
                        tasks.count {
                            it.action == action &&
                                !it.isDone
                        },
                    )
                },
                tasks = tasks.filter { it.action == CareAction.Water }.sortedBy { it.isDone },
                ownerInitial = "R",
            ),
            onActionSelected = {},
            onToggleDone = {},
            onOpenPlant = {},
            onScan = {},
            onOpenSettings = {},
        )
    }

    @Test
    fun scanResult() = paparazzi.stillSnapshot {
        ScanScreen(
            state = ScanUiState(ScanMode.Health, progress = 100, result = FakeCareAssistant().result(ScanMode.Health)),
            onClose = {},
            onModeSelected = {},
            onCheckAgain = {},
            onToggleFlash = {},
            onSeeWhatToDo = {},
            onAsk = {},
            onOpenPlus = {},
        )
    }

    @Test
    fun plantDetail() = paparazzi.stillSnapshot {
        PlantDetailScreen(
            state = PlantDetailUiState(plant = SampleGarden.hibiscus, isLoading = false, doneSteps = setOf(0)),
            onBack = {},
            onTalk = {},
            onToggleStep = {},
            onToggleRecording = {},
        )
    }

    @Test
    fun talk() = paparazzi.stillSnapshot {
        TalkScreen(
            state = TalkUiState(
                plantName = "Hibiscus",
                plantKind = PlantKind.Hibiscus,
                messages = listOf(
                    ChatMessage(0, fromOwner = true, text = "Why are the leaves turning yellow?"),
                    ChatMessage(1, fromOwner = false, text = "Most likely too much water. Water every 3 days."),
                    ChatMessage(2, fromOwner = true, text = "Remind me"),
                    ChatMessage(
                        3,
                        fromOwner = false,
                        text = "Done. I will remind you on Thursday.",
                        reminderSet = "Thu 7:00 AM",
                    ),
                ),
            ),
            onBack = {},
            onAsk = {},
            onMicTapped = {},
        )
    }

    @Test
    fun reminders() = paparazzi.stillSnapshot {
        val all = runBlocking { FakeReminderRepository().observeReminders().first() }
        RemindersScreen(
            state = RemindersUiState(
                days = (0 until 7).map { day.plus(DatePeriod(days = it)) },
                reminders = all.filter { day.dayOfWeek in it.days }.sortedBy { it.time },
            ),
            onDaySelected = {},
            onToggle = {},
            onOpenSheet = {},
            onCloseSheet = {},
            onDraftChanged = {},
            onSave = {},
        )
    }

    @Test
    fun garden() = paparazzi.stillSnapshot {
        GardenScreen(
            state = GardenUiState(stats = GardenStats(500, 6, 11), beds = SampleGarden.beds),
            onQueryChanged = {},
            onFilterSelected = {},
            onOpenPlant = {},
            onAddPlant = {},
        )
    }

    @Test
    fun addPlant() = paparazzi.stillSnapshot {
        AddPlantScreen(
            state = AddPlantUiState(
                photo = PhotoStep.Taken,
                guess = NameGuess("Jasmine", PlantKind.Jasmine, 88),
                name = "Jasmine",
            ),
            actions = AddPlantActions(),
        )
    }

    @Test
    fun settings() = paparazzi.stillSnapshot {
        SettingsScreen(
            state = SettingsUiState(owner = Owner("Ruchira", SignInMethod.Google), plantCount = 500),
            actions = SettingsActions(),
        )
    }

    @Test
    fun plus() = paparazzi.stillSnapshot {
        PlusScreen(
            state = PlusUiState(status = PlusStatus(checksUsed = 7)),
            onBack = {},
            onPeriodSelected = {},
            onToggleAdvanced = {},
            onStart = {},
        )
    }
}
