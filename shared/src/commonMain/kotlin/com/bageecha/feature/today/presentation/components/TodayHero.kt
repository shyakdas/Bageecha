@file:Suppress("MagicNumber")

package com.bageecha.feature.today.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.today.presentation.TodayUiState
import com.bageecha.resources.Res
import com.bageecha.resources.today_all_done
import com.bageecha.resources.today_all_done_sub
import com.bageecha.resources.today_empty_body
import com.bageecha.resources.today_empty_title
import com.bageecha.resources.today_need_you
import com.bageecha.resources.today_need_you_one
import com.bageecha.resources.today_need_you_sub
import com.bageecha.resources.today_progress_of
import com.bageecha.ui.components.ProgressRing
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.ForestRaised
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The deep-green card: a ring of jobs done today and what is left. */
@Composable
fun TodayHero(
    state: TodayUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // One stop for a screen reader: "3 of 8 done", then the title and the line under it.
            .semantics(mergeDescendants = true) {}
            .softShadow(Shapes.Card)
            .background(Brush.linearGradient(listOf(ForestRaised, ForestFill)), Shapes.Card)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ProgressRing(
            progress = state.progress,
            size = 96.dp,
            strokeWidth = 10.dp,
            color = Lime,
            trackColor = Color.White.copy(alpha = 0.14f),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = state.doneCount,
                    transitionSpec = {
                        (slideInVertically { -it } + fadeIn()) togetherWith
                            (slideOutVertically { it } + fadeOut())
                    },
                    label = "doneCount",
                ) { count ->
                    Text(count.toString(), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                }
                Text(
                    stringResource(Res.string.today_progress_of, state.totalCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MintInk,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val title = when {
                !state.hasPlants -> stringResource(Res.string.today_empty_title)
                state.openCount == 0 -> stringResource(Res.string.today_all_done)
                state.openCount == 1 -> stringResource(Res.string.today_need_you_one)
                else -> stringResource(Res.string.today_need_you, state.openCount)
            }
            val body = when {
                !state.hasPlants -> stringResource(Res.string.today_empty_body)
                state.openCount == 0 -> stringResource(Res.string.today_all_done_sub)
                else -> stringResource(Res.string.today_need_you_sub, state.minutesLeft)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MintInk)
        }
    }
}
