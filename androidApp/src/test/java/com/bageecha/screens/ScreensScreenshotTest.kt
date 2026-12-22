package com.bageecha.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.bageecha.feature.addplant.presentation.AddPlantUiState
import com.bageecha.feature.addplant.presentation.screen.AddPlantActions
import com.bageecha.feature.addplant.presentation.screen.AddPlantScreen
import com.bageecha.feature.assistant.domain.HealthCheck
import com.bageecha.feature.auth.domain.Owner
import com.bageecha.feature.auth.domain.SignInMethod
import com.bageecha.feature.auth.domain.SignInProblem
import com.bageecha.feature.auth.presentation.SignInUiState
import com.bageecha.feature.auth.presentation.VerifyCodeUiState
import com.bageecha.feature.auth.presentation.screen.SignInScreen
import com.bageecha.feature.auth.presentation.screen.VerifyCodeScreen
import com.bageecha.feature.bed.presentation.BedUiState
import com.bageecha.feature.bed.presentation.screen.BedScreen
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
import com.bageecha.feature.reminders.presentation.RemindersUiState
import com.bageecha.feature.reminders.presentation.screen.RemindersScreen
import com.bageecha.feature.scan.presentation.HealthCheckState
import com.bageecha.feature.scan.presentation.PlantChoice
import com.bageecha.feature.scan.presentation.ScanUiState
import com.bageecha.feature.scan.presentation.screen.ScanScreen
import com.bageecha.feature.settings.presentation.SettingsUiState
import com.bageecha.feature.settings.presentation.screen.ProfileScreen
import com.bageecha.feature.settings.presentation.screen.SettingsActions
import com.bageecha.feature.settings.presentation.screen.SettingsScreen
import com.bageecha.feature.talk.presentation.ChatMessage
import com.bageecha.feature.talk.presentation.TalkUiState
import com.bageecha.feature.talk.presentation.screen.TalkScreen
import com.bageecha.feature.tips.domain.TipButton
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.domain.TipStep
import com.bageecha.feature.tips.presentation.components.CoachMark
import com.bageecha.feature.today.presentation.ActionTab
import com.bageecha.feature.today.presentation.Greeting
import com.bageecha.feature.today.presentation.TodayUiState
import com.bageecha.feature.today.presentation.screen.TodayScreen
import com.bageecha.testing.stillSnapshot
import com.bageecha.ui.components.OpeningScreen
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test

/** One still of every screen and its loading, empty and error states, for review and to catch layout changes. */
class ScreensScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val day = LocalDate(2026, 12, 21)
    private val week = (0 until 7).map { day.plus(DatePeriod(days = it)) }
    private val scanPlants = listOf(
        PlantChoice("rose", "Desi rose", PlantKind.Rose),
        PlantChoice("tulsi", "Tulsi", PlantKind.Tulsi),
        PlantChoice("money", "Money plant", PlantKind.Money),
    )

    @Test
    fun opening() = paparazzi.stillSnapshot { OpeningScreen() }

    @Test
    fun welcome() = paparazzi.stillSnapshot {
        WelcomeScreen(WelcomeUiState(), onLanguagePicked = {}, onGetStarted = {})
    }

    @Test
    fun signIn() = paparazzi.stillSnapshot {
        SignInScreen(SignInUiState(phoneNumber = "9876543210"), {}, {}, {}, {})
    }

    @Test
    fun signInProblem() = paparazzi.stillSnapshot {
        SignInScreen(SignInUiState(phoneNumber = "9876543210", problem = SignInProblem.TooManyTries), {}, {}, {}, {})
    }

    @Test
    fun verifyCode() = paparazzi.stillSnapshot {
        VerifyCodeScreen(VerifyCodeUiState(phoneNumber = "9876543210", code = "482", secondsLeft = 18), {}, {}, {}, {})
    }

    @Test
    fun verifyCodeWrong() = paparazzi.stillSnapshot {
        VerifyCodeScreen(
            VerifyCodeUiState(phoneNumber = "9876543210", code = "482913", problem = SignInProblem.WrongCode),
            {},
            {},
            {},
            {},
        )
    }

    @Test
    fun today() = paparazzi.stillSnapshot {
        TodayScreen(
            state = todayState(isOffline = false),
            onActionSelected = {},
            onToggleDone = {},
            onOpenPlant = {},
            onScan = {},
            onOpenSettings = {},
        )
    }

    @Test
    fun todayOffline() = paparazzi.stillSnapshot {
        TodayScreen(todayState(isOffline = true), {}, {}, {}, {}, {})
    }

    @Test
    fun todayNotificationsOff() = paparazzi.stillSnapshot {
        TodayScreen(todayState(isOffline = false), {}, {}, {}, {}, {}, notificationsOff = true)
    }

    @Test
    fun todayLoading() = paparazzi.stillSnapshot {
        TodayScreen(TodayUiState(isLoading = true), {}, {}, {}, {}, {})
    }

    @Test
    fun todayNewGarden() = paparazzi.stillSnapshot {
        TodayScreen(
            TodayUiState(
                now = LocalDateTime(day, LocalTime(18, 30)),
                greeting = Greeting.Evening,
                hasPlants = false,
                isLoading = false,
                ownerInitial = "A",
            ),
            {},
            {},
            {},
            {},
            {},
        )
    }

    /** The first tip on a new garden: the add-plant button in the spotlight, the card under it. */
    @Test
    fun firstTip() = paparazzi.stillSnapshot {
        Box(Modifier.fillMaxSize()) {
            TodayScreen(
                TodayUiState(
                    now = LocalDateTime(day, LocalTime(18, 30)),
                    greeting = Greeting.Evening,
                    hasPlants = false,
                    isLoading = false,
                    ownerInitial = "A",
                ),
                {},
                {},
                {},
                {},
                {},
            )
            CoachMark(
                step = TipStep.AddPlant,
                target = TipId.AddPlant,
                targetBounds = Rect(left = 110f, top = 1480f, right = 970f, bottom = 1634f),
                button = TipButton.ShowMe,
                stepNumber = 1,
                stepCount = TipStep.entries.size,
                isLastStep = false,
                onPrimary = {},
                onSkip = {},
                onTargetTap = {},
            )
        }
    }

    @Test
    fun todayFailed() = paparazzi.stillSnapshot {
        TodayScreen(TodayUiState(isLoading = false, loadFailed = true), {}, {}, {}, {}, {})
    }

    @Test
    fun scan() = paparazzi.stillSnapshot {
        ScanScreen(ScanUiState(plants = scanPlants), {}, {}, {}, {}, {}, {})
    }

    @Test
    fun scanResult() = paparazzi.stillSnapshot { ScanResult() }

    /** The largest text size: both buttons under the result keep their whole label (issue #23). */
    @Test
    fun scanResultLargestText() = paparazzi.stillSnapshot {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) { ScanResult() }
    }

    @Composable
    private fun ScanResult() {
        ScanScreen(
            state = ScanUiState(
                check = HealthCheckState.Done(
                    photo = byteArrayOf(),
                    check = HealthCheck(
                        isPlant = true,
                        plantName = "Rose",
                        title = "Black spot",
                        needsCare = true,
                        confidencePercent = 86,
                        steps = listOf(
                            "Pick off the spotted leaves and throw them away.",
                            "Water the soil in the morning, not the leaves.",
                            "Spray neem oil once a week for three weeks.",
                        ),
                    ),
                ),
                plants = scanPlants,
                selectedPlantId = "rose",
            ),
            onClose = {},
            onTakePhoto = {},
            onRetry = {},
            onPlantPicked = {},
            onSeeWhatToDo = {},
            onAsk = {},
        )
    }

    @Test
    fun scanFailed() = paparazzi.stillSnapshot {
        ScanScreen(ScanUiState(check = HealthCheckState.Failed(byteArrayOf())), {}, {}, {}, {}, {}, {})
    }

    @Test
    fun plantDetail() = paparazzi.stillSnapshot {
        PlantDetailScreen(
            state = PlantDetailUiState(plant = SampleData.rose, isLoading = false),
            onBack = {},
            onTalk = {},
            onToggleStep = {},
        )
    }

    @Test
    fun plantMissing() = paparazzi.stillSnapshot {
        PlantDetailScreen(PlantDetailUiState(isLoading = false), {}, {}, {})
    }

    @Test
    fun talk() = paparazzi.stillSnapshot {
        TalkScreen(
            state = TalkUiState(
                plantName = "Desi rose",
                plantKind = PlantKind.Rose,
                messages = listOf(
                    ChatMessage(0, fromOwner = true, text = "Why are there black spots on the leaves?"),
                    ChatMessage(1, fromOwner = false, text = "It looks like black spot. Take off the spotted leaves."),
                    ChatMessage(2, fromOwner = true, text = "Should I spray something?"),
                    ChatMessage(3, fromOwner = false, text = "", failed = true),
                ),
                draft = "How often should I feed it?",
            ),
            canTalk = true,
            onBack = {},
            onAsk = {},
            onDraftChanged = {},
            onSend = {},
            onRetry = {},
            onMicTapped = {},
        )
    }

    @Test
    fun reminders() = paparazzi.stillSnapshot {
        RemindersScreen(
            state = RemindersUiState(
                days = week,
                reminders = SampleData.reminders,
                bedNames = SampleData.beds.map { it.name },
                hasAny = true,
                isLoading = false,
            ),
            onDaySelected = {},
            onToggle = {},
            onEdit = {},
            onOpenSheet = {},
            onCloseSheet = {},
            onDraftChanged = {},
            onSave = {},
        )
    }

    @Test
    fun remindersEmpty() = paparazzi.stillSnapshot {
        RemindersScreen(RemindersUiState(days = week, isLoading = false), {}, {}, {}, {}, {}, {}, {})
    }

    @Test
    fun garden() = paparazzi.stillSnapshot {
        GardenScreen(
            state = GardenUiState(stats = GardenStats(57, 4, 5), beds = SampleData.beds, isLoading = false),
            onQueryChanged = {},
            onFilterSelected = {},
            onOpenBed = {},
            onAddPlant = {},
        )
    }

    @Test
    fun gardenLoading() = paparazzi.stillSnapshot {
        GardenScreen(GardenUiState(), {}, {}, {}, {})
    }

    @Test
    fun gardenEmpty() = paparazzi.stillSnapshot {
        GardenScreen(GardenUiState(isLoading = false), {}, {}, {}, {})
    }

    @Test
    fun gardenNoMatch() = paparazzi.stillSnapshot {
        GardenScreen(
            GardenUiState(stats = GardenStats(57, 4, 5), query = "orchid", isLoading = false),
            {},
            {},
            {},
            {},
        )
    }

    @Test
    fun bed() = paparazzi.stillSnapshot {
        BedScreen(BedUiState(bed = SampleData.frontBed, isLoading = false), {}, {}, {}, {})
    }

    @Test
    fun addPlant() = paparazzi.stillSnapshot {
        AddPlantScreen(
            state = AddPlantUiState(
                kind = PlantKind.Jasmine,
                name = "Mogra",
                bedName = "Front garden",
                bedNames = SampleData.beds.map { it.name },
            ),
            actions = AddPlantActions(),
        )
    }

    @Test
    fun settings() = paparazzi.stillSnapshot {
        SettingsScreen(
            state = SettingsUiState(owner = Owner("owner-1", "Asha", SignInMethod.Google), plantCount = 57),
            actions = SettingsActions(),
        )
    }

    @Test
    fun settingsDark() = paparazzi.stillSnapshot(dark = true) {
        SettingsScreen(
            state = SettingsUiState(owner = Owner("owner-1", "Asha", SignInMethod.Google), plantCount = 57),
            actions = SettingsActions(),
        )
    }

    @Test
    fun profile() = paparazzi.stillSnapshot {
        ProfileScreen(
            state = SettingsUiState(owner = Owner("owner-1", "Asha", SignInMethod.Google), plantCount = 57),
            onBack = {},
            onSignOut = {},
            appVersion = "1.0.0 (1)",
        )
    }

    @Test
    fun plus() = paparazzi.stillSnapshot {
        PlusScreen(
            state = PlusUiState(status = PlusStatus(checksUsed = 7)),
            onBack = {},
            onPeriodSelected = {},
        )
    }

    private fun todayState(isOffline: Boolean): TodayUiState {
        val tasks = SampleData.tasks
        return TodayUiState(
            now = LocalDateTime(day, LocalTime(18, 30)),
            greeting = Greeting.Evening,
            doneCount = tasks.count { it.isDone },
            totalCount = tasks.size,
            tabs = CareAction.entries.map { action ->
                ActionTab(action, tasks.count { it.action == action && !it.isDone })
            },
            tasks = tasks.filter { it.action == CareAction.Water }.sortedBy { it.isDone },
            ownerInitial = "A",
            isLoading = false,
            isOffline = isOffline,
        )
    }
}
