package com.bageecha.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.bageecha.feature.addplant.presentation.screen.AddPlantRoute
import com.bageecha.feature.auth.presentation.screen.SignInRoute
import com.bageecha.feature.auth.presentation.screen.VerifyCodeRoute
import com.bageecha.feature.bed.presentation.screen.BedRoute
import com.bageecha.feature.garden.presentation.screen.GardenRoute
import com.bageecha.feature.onboarding.presentation.screen.WelcomeRoute
import com.bageecha.feature.plant.presentation.screen.PlantDetailRoute
import com.bageecha.feature.plus.presentation.screen.PlusRoute
import com.bageecha.feature.reminders.presentation.screen.RemindersRoute
import com.bageecha.feature.scan.presentation.screen.ScanRoute
import com.bageecha.feature.settings.presentation.screen.ProfileRoute
import com.bageecha.feature.settings.presentation.screen.SettingsRoute
import com.bageecha.feature.talk.presentation.screen.TalkRoute
import com.bageecha.feature.today.presentation.screen.TodayRoute

/** The whole app's navigation graph. Main tabs fade; inner screens slide in from the side. */
@Composable
fun BageechaNavHost(
    navController: NavHostController,
    startDestination: AppDestination,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { slideIn() },
        exitTransition = { fadeOut(tween(FADE_MILLIS)) },
        popEnterTransition = { fadeIn(tween(FADE_MILLIS)) },
        popExitTransition = { slideOut() },
    ) {
        authGraph(navController)
        mainTabs(navController)
        innerScreens(navController)
    }
}

private fun NavGraphBuilder.authGraph(navController: NavHostController) {
    composable<AppDestination.Welcome> {
        WelcomeRoute(onGetStarted = { navController.navigate(AppDestination.SignIn) })
    }
    composable<AppDestination.SignIn> {
        SignInRoute(
            onBack = { navController.popBackStack() },
            onCodeSent = { phone -> navController.navigate(AppDestination.VerifyCode(phone)) },
            onSignedIn = { navController.openHome() },
        )
    }
    composable<AppDestination.VerifyCode> { entry ->
        VerifyCodeRoute(
            phoneNumber = entry.toRoute<AppDestination.VerifyCode>().phoneNumber,
            onBack = { navController.popBackStack() },
            onVerified = { navController.openHome() },
        )
    }
}

private fun NavGraphBuilder.mainTabs(navController: NavHostController) {
    composable<AppDestination.Today>(enterTransition = { tabFade() }, popEnterTransition = { tabFade() }) {
        TodayRoute(
            onOpenPlant = { navController.navigate(AppDestination.PlantDetail(it)) },
            onScan = { navController.navigate(AppDestination.Scan) },
            onOpenSettings = { navController.openTab(MainTab.Settings) },
            onAddPlant = { navController.navigate(AppDestination.AddPlant) },
        )
    }
    composable<AppDestination.Garden>(enterTransition = { tabFade() }, popEnterTransition = { tabFade() }) {
        GardenRoute(
            onOpenBed = { navController.navigate(AppDestination.Bed(it)) },
            onAddPlant = { navController.navigate(AppDestination.AddPlant) },
        )
    }
    composable<AppDestination.Reminders>(enterTransition = { tabFade() }, popEnterTransition = { tabFade() }) {
        RemindersRoute()
    }
    composable<AppDestination.Settings>(enterTransition = { tabFade() }, popEnterTransition = { tabFade() }) {
        SettingsRoute(
            onOpenProfile = { navController.navigate(AppDestination.Profile) },
            onOpenPlus = { navController.navigate(AppDestination.Plus) },
        )
    }
}

private fun NavGraphBuilder.innerScreens(navController: NavHostController) {
    composable<AppDestination.Scan> {
        ScanRoute(
            onClose = { navController.popBackStack() },
            onSeeWhatToDo = { navController.navigate(AppDestination.PlantDetail(it)) },
            onAsk = { navController.navigate(AppDestination.Talk(it)) },
            onOpenPlus = { navController.navigate(AppDestination.Plus) },
        )
    }
    composable<AppDestination.PlantDetail> { entry ->
        PlantDetailRoute(
            plantId = entry.toRoute<AppDestination.PlantDetail>().plantId,
            onBack = { navController.popBackStack() },
            onTalk = { navController.navigate(AppDestination.Talk(it)) },
        )
    }
    composable<AppDestination.Bed> { entry ->
        BedRoute(
            bedId = entry.toRoute<AppDestination.Bed>().bedId,
            onBack = { navController.popBackStack() },
            onOpenPlant = { navController.navigate(AppDestination.PlantDetail(it)) },
            onAddPlant = { navController.navigate(AppDestination.AddPlant) },
        )
    }
    composable<AppDestination.Talk> { entry ->
        TalkRoute(plantId = entry.toRoute<AppDestination.Talk>().plantId, onBack = { navController.popBackStack() })
    }
    composable<AppDestination.AddPlant> {
        AddPlantRoute(
            onBack = { navController.popBackStack() },
            onSeeGarden = { navController.popBackStack() },
        )
    }
    composable<AppDestination.Plus> {
        PlusRoute(onBack = { navController.popBackStack() })
    }
    composable<AppDestination.Profile> {
        ProfileRoute(onBack = { navController.popBackStack() })
    }
}

/** After sign-in: Today becomes the bottom of the stack, so Back leaves the app. */
private fun NavHostController.openHome() = navigate(AppDestination.Today) {
    popUpTo(graph.id) { inclusive = true }
}

/** Back to Welcome with nothing behind it, after signing out here or on another phone. */
fun NavHostController.signOut() = navigate(AppDestination.Welcome) {
    popUpTo(graph.id) { inclusive = true }
}

/** Switches tabs the usual way: one copy of each tab, state kept, Back returns to Today. */
fun NavHostController.openTab(tab: MainTab) = navigate(tab.destination) {
    popUpTo(AppDestination.Today) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideIn(): EnterTransition =
    slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(SLIDE_MILLIS)) +
        fadeIn(tween(SLIDE_MILLIS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideOut(): ExitTransition =
    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(SLIDE_MILLIS)) +
        fadeOut(tween(SLIDE_MILLIS))

private fun tabFade(): EnterTransition = fadeIn(tween(FADE_MILLIS))

private const val SLIDE_MILLIS = 300
private const val FADE_MILLIS = 220
