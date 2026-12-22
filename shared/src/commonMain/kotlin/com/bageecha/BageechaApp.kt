package com.bageecha

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bageecha.core.data.SaveProblems
import com.bageecha.feature.auth.domain.AuthRepository
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.feature.tips.presentation.LocalTipHost
import com.bageecha.feature.tips.presentation.TipHost
import com.bageecha.feature.tips.presentation.screen.TipOverlayRoute
import com.bageecha.navigation.AppDestination
import com.bageecha.navigation.BageechaNavHost
import com.bageecha.navigation.MainTab
import com.bageecha.navigation.TabRequests
import com.bageecha.navigation.openTab
import com.bageecha.navigation.signOut
import com.bageecha.ui.components.BottomBar
import com.bageecha.ui.components.OpeningScreen
import com.bageecha.ui.components.SaveProblemToast
import com.bageecha.ui.locale.ProvideAppLanguage
import com.bageecha.ui.motion.LocalReduceMotion
import com.bageecha.ui.motion.systemReduceMotion
import com.bageecha.ui.photo.LocalPlantPhotos
import com.bageecha.ui.photo.PlantPhotos
import com.bageecha.ui.theme.BageechaTheme
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.SystemAppearance
import com.bageecha.ui.theme.isDark
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

/**
 * The shared app root for Android and iOS: the chosen app language, theme, the in-app text size on
 * top of the phone's own, reduced motion, plant photos for lists and cards, the navigation graph,
 * the floating bottom bar on the four main tabs, and the app-wide states (opening, signed out
 * elsewhere, a change the cloud refused).
 */
@Composable
fun BageechaApp(
    settingsRepository: SettingsRepository = koinInject(),
    auth: AuthRepository = koinInject(),
    saveProblems: SaveProblems = koinInject(),
    plantPhotos: PlantPhotos = koinInject(),
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val authReady by auth.isReady.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.textSize.scale),
        LocalReduceMotion provides systemReduceMotion(),
        LocalPlantPhotos provides plantPhotos,
    ) {
        ProvideAppLanguage(settings.language) {
            val dark = settings.themeMode.isDark()
            SystemAppearance(settings.themeMode, dark)
            BageechaTheme(dark = dark) {
                if (authReady) AppContent(auth, saveProblems) else OpeningScreen()
            }
        }
    }
}

@Composable
private fun AppContent(
    auth: AuthRepository,
    saveProblems: SaveProblems,
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = entry?.destination?.mainTab()
    val owner by auth.owner.collectAsStateWithLifecycle()
    // Chosen once: a signed-in owner opens straight on Today.
    val start = remember { if (auth.owner.value != null) AppDestination.Today else AppDestination.Welcome }
    var showSaveProblem by remember { mutableStateOf(false) }
    val tipHost = remember { TipHost() }

    LaunchedEffect(owner) {
        val destination = navController.currentDestination
        if (owner == null && destination != null && !destination.isSignInStep()) navController.signOut()
    }
    // A tapped reminder notification opens the Reminders tab once someone is signed in.
    val requestedTab by TabRequests.requested.collectAsStateWithLifecycle()
    LaunchedEffect(owner, requestedTab) {
        val tab = requestedTab
        if (owner != null && tab != null) {
            navController.openTab(tab)
            TabRequests.handled()
        }
    }
    LaunchedEffect(saveProblems) {
        saveProblems.failures.collect {
            showSaveProblem = true
            delay(SAVE_PROBLEM_MILLIS)
            showSaveProblem = false
        }
    }

    CompositionLocalProvider(LocalTipHost provides tipHost) {
        Box(Modifier.fillMaxSize()) {
            AppLayers(navController, start, currentTab, showSaveProblem, saveProblems) { showSaveProblem = false }
            // Over everything on the main tabs: first-run tips for a new gardener, once signed in.
            if (owner != null && currentTab != null) TipOverlayRoute(tipHost)
        }
    }
}

/** The screens, the bottom bar on the main tabs, and the toast for a change the cloud refused. */
@Composable
private fun AppLayers(
    navController: NavHostController,
    start: AppDestination,
    currentTab: MainTab?,
    showSaveProblem: Boolean,
    saveProblems: SaveProblems,
    onHideSaveProblem: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Paper)) {
        BageechaNavHost(navController, start, Modifier.fillMaxSize())
        AnimatedVisibility(
            visible = currentTab != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomBar(
                selected = currentTab ?: MainTab.Today,
                onSelect = { tab -> navController.openTab(tab) },
                modifier = Modifier.navigationBarsPadding().padding(Dimens.Gap16),
            )
        }
        AnimatedVisibility(
            visible = showSaveProblem,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = Dimens.Gap16, end = Dimens.Gap16, bottom = Dimens.BottomBarClearance),
        ) {
            SaveProblemToast(
                onRetry = {
                    onHideSaveProblem()
                    saveProblems.retry()
                },
            )
        }
    }
}

private fun NavDestination.mainTab(): MainTab? = MainTab.entries.firstOrNull { tab ->
    hasRoute(tab.destination::class)
}

private fun NavDestination.isSignInStep(): Boolean =
    hasRoute(AppDestination.Welcome::class) ||
        hasRoute(AppDestination.SignIn::class) ||
        hasRoute(AppDestination.VerifyCode::class)

private const val SAVE_PROBLEM_MILLIS = 6_000L
