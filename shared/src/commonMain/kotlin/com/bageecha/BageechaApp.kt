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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bageecha.feature.settings.domain.SettingsRepository
import com.bageecha.navigation.BageechaNavHost
import com.bageecha.navigation.MainTab
import com.bageecha.navigation.openTab
import com.bageecha.ui.components.BottomBar
import com.bageecha.ui.motion.LocalReduceMotion
import com.bageecha.ui.motion.systemReduceMotion
import com.bageecha.ui.theme.BageechaTheme
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Paper
import org.koin.compose.koinInject

/**
 * The shared app root for Android and iOS: theme, the in-app text size on top of the phone's own,
 * reduced motion, the navigation graph and the floating bottom bar on the four main tabs.
 */
@Composable
fun BageechaApp(settingsRepository: SettingsRepository = koinInject()) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * settings.textSize.scale),
        LocalReduceMotion provides systemReduceMotion(),
    ) {
        BageechaTheme {
            val navController = rememberNavController()
            val entry by navController.currentBackStackEntryAsState()
            val currentTab = entry?.destination?.mainTab()
            Box(Modifier.fillMaxSize().background(Paper)) {
                BageechaNavHost(navController, Modifier.fillMaxSize())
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
            }
        }
    }
}

private fun NavDestination.mainTab(): MainTab? = MainTab.entries.firstOrNull { tab ->
    hasRoute(tab.destination::class)
}
