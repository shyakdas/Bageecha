@file:Suppress("MagicNumber")

package com.bageecha.feature.onboarding.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.feature.onboarding.presentation.WelcomeUiState
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.resources.Res
import com.bageecha.resources.app_name
import com.bageecha.resources.welcome_feature_health
import com.bageecha.resources.welcome_feature_list
import com.bageecha.resources.welcome_feature_reminders
import com.bageecha.resources.welcome_get_started
import com.bageecha.resources.welcome_intro
import com.bageecha.resources.welcome_kicker
import com.bageecha.resources.welcome_language
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.motion.bob
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.ForestRaised
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** First screen: what the app does, the language, and Get started. */
@Composable
fun WelcomeScreen(
    state: WelcomeUiState,
    onLanguagePicked: (AppLanguage) -> Unit,
    onGetStarted: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(ForestFill)) {
        WelcomeHero(Modifier.fillMaxWidth().fillMaxHeight(HERO_FRACTION))
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(SHEET_FRACTION)
                .background(Paper, Shapes.Sheet)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Text(
                text = stringResource(Res.string.welcome_intro),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                ),
                color = Ink,
                modifier = Modifier.riseIn(0),
            )
            FeatureList(Modifier.riseIn(1))
            LanguagePicker(state, onLanguagePicked, Modifier.riseIn(2))
            Spacer(Modifier.height(Dimens.Gap4))
            PrimaryButton(onClick = onGetStarted, modifier = Modifier.fillMaxWidth().riseIn(3)) {
                Text(stringResource(Res.string.welcome_get_started))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun WelcomeHero(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.radialGradient(listOf(Color(0xFF2B7A52), ForestRaised, ForestFill), radius = 900f),
        ),
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 30.dp, end = 46.dp)
                .size(84.dp)
                .bob()
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFFE59A), Color(0xFFF7C95B), Color.Transparent)),
                    CircleShape,
                ),
        )
        Column(Modifier.statusBarsPadding().padding(start = 28.dp, top = 24.dp)) {
            Text(stringResource(Res.string.welcome_kicker), style = MaterialTheme.typography.labelMedium, color = Lime)
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                modifier = Modifier.asHeading().padding(top = 6.dp),
            )
        }
        Ground(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Ground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(170.dp)) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(62.dp).background(Color(0xFF8B5A3C)))
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 58.dp)
                .fillMaxWidth()
                .height(10.dp)
                .background(Color(0xFFA86E4A)),
        )
        Row(
            modifier = Modifier.align(
                Alignment.BottomCenter,
            ).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 62.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            PlantArt(PlantKind.Tulsi, size = 104.dp, swaying = true, modifier = Modifier.riseIn(1, 60f))
            PlantArt(PlantKind.Money, size = 140.dp, swaying = true, modifier = Modifier.riseIn(0, 60f))
            PlantArt(PlantKind.Hibiscus, size = 104.dp, swaying = true, modifier = Modifier.riseIn(2, 60f))
        }
    }
}

@Composable
private fun FeatureList(modifier: Modifier = Modifier) {
    val features = listOf(
        Res.string.welcome_feature_health,
        Res.string.welcome_feature_list,
        Res.string.welcome_feature_reminders,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap10)) {
        features.forEach { feature ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
            ) {
                Box(Modifier.size(36.dp).background(LeafWash, RoundedSmall), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Leaf, modifier = Modifier.size(20.dp))
                }
                Text(stringResource(feature), style = MaterialTheme.typography.titleSmall, color = Ink)
            }
        }
    }
}

@Composable
private fun LanguagePicker(
    state: WelcomeUiState,
    onLanguagePicked: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(stringResource(Res.string.welcome_language), style = MaterialTheme.typography.labelMedium, color = InkSoft)
        LazyRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(state.languages, key = { it.tag }) { language ->
                ChoiceChip(
                    text = language.nativeName,
                    selected = language == state.selected,
                    onClick = { onLanguagePicked(language) },
                    accessibilityLabel = language.englishName,
                )
            }
        }
    }
}

private val RoundedSmall = RoundedCornerShape(12.dp)
private const val HERO_FRACTION = 0.53f
private const val SHEET_FRACTION = 0.5f
