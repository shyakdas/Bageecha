@file:Suppress("MagicNumber")

package com.bageecha.feature.today.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bageecha.core.format.DateFormats
import com.bageecha.feature.garden.domain.model.CareAction
import com.bageecha.feature.garden.domain.model.CareTask
import com.bageecha.resources.Res
import com.bageecha.resources.a11y_open_plant
import com.bageecha.resources.today_checked
import com.bageecha.resources.today_detail_done
import com.bageecha.resources.today_detail_due
import com.bageecha.resources.today_detail_late
import com.bageecha.resources.today_detail_late_one
import com.bageecha.resources.today_fed
import com.bageecha.resources.today_mark_checked
import com.bageecha.resources.today_mark_fed
import com.bageecha.resources.today_mark_watered
import com.bageecha.resources.today_undo
import com.bageecha.resources.today_watered
import com.bageecha.ui.accessibility.announceChanges
import com.bageecha.ui.accessibility.spokenAs
import com.bageecha.ui.components.PlantPicture
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.SoftCard
import com.bageecha.ui.locale.LocalDateNames
import com.bageecha.ui.motion.bouncySpring
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Shapes
import com.bageecha.ui.theme.Sky
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** One job on today's list: the plant, what is wrong if anything, and the button that does it. */
@Composable
fun CareTaskCard(
    task: CareTask,
    onToggleDone: () -> Unit,
    onOpenPlant: () -> Unit,
    modifier: Modifier = Modifier,
    showDrops: Boolean = false,
) {
    SoftCard(modifier = modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(Res.string.a11y_open_plant),
                    onClick = onOpenPlant,
                )
                // Says the card again when the job is marked done or undone.
                .announceChanges(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap14),
        ) {
            PlantPicture(task.kind, task.plantId, artSize = 64.dp, modifier = Modifier.size(72.dp)) {
                if (showDrops && task.isDone) WaterDrops()
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.Gap4)) {
                Text(task.plantName, style = MaterialTheme.typography.titleMedium, color = Ink)
                Text(taskDetail(task), style = MaterialTheme.typography.bodySmall, color = InkSoft)
                task.issue?.let { issue ->
                    Text(
                        issue,
                        style = MaterialTheme.typography.labelSmall,
                        color = CareInk,
                        modifier = Modifier.background(
                            CareWash,
                            Shapes.Pill,
                        ).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            DoneBadge(task)
        }
        CardAction(task, onToggleDone, Modifier.padding(top = Dimens.Gap12).fillMaxWidth())
    }
}

@Composable
private fun DoneBadge(task: CareTask) {
    AnimatedVisibility(
        visible = task.isDone,
        enter = scaleIn(bouncySpring()) + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        val label = when (task.action) {
            CareAction.Water -> Res.string.today_watered
            CareAction.Feed -> Res.string.today_fed
            CareAction.Check -> Res.string.today_checked
        }
        Row(
            modifier = Modifier.background(LeafWash, Shapes.Pill).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = Leaf,
                modifier = Modifier.size(Dimens.IconSmall),
            )
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = Leaf)
        }
    }
}

@Composable
private fun CardAction(
    task: CareTask,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Many cards share the same button text, so the spoken label adds the plant's name.
    when {
        task.isDone -> {
            val label = stringResource(Res.string.today_undo)
            SecondaryButton(onClick = onToggleDone, modifier = modifier.spokenAs("${task.plantName}, $label")) {
                Text(label)
            }
        }

        else -> {
            val label = stringResource(
                when (task.action) {
                    CareAction.Water -> Res.string.today_mark_watered
                    CareAction.Feed -> Res.string.today_mark_fed
                    CareAction.Check -> Res.string.today_mark_checked
                },
            )
            PrimaryButton(onClick = onToggleDone, modifier = modifier.spokenAs("${task.plantName}, $label")) {
                Text(label)
            }
        }
    }
}

/** Where the plant is and how the job stands: "Terrace pots · 2 days late", "· done 7:10 AM". */
@Composable
private fun taskDetail(task: CareTask): String {
    val bed = task.bedName
    val doneAt = task.doneAt
    return when {
        doneAt != null -> stringResource(
            Res.string.today_detail_done,
            bed,
            DateFormats.time(
                doneAt.toLocalDateTime(TimeZone.currentSystemDefault()).time,
                names = LocalDateNames.current,
            ),
        )

        task.daysLate == 1 -> stringResource(Res.string.today_detail_late_one, bed)

        task.daysLate > 1 -> stringResource(Res.string.today_detail_late, bed, task.daysLate)

        else -> stringResource(Res.string.today_detail_due, bed)
    }
}

/** Three drops fall into the pot when a plant is marked watered. */
@Composable
private fun WaterDrops() {
    if (!motionEnabled()) return
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(DROP_MILLIS)) }
    Canvas(Modifier.fillMaxSize()) {
        val progress = fall.value
        if (progress >= 1f) return@Canvas
        repeat(DROPS) { index ->
            val local = (progress * 1.4f - index * 0.15f).coerceIn(0f, 1f)
            val x = size.width * (0.35f + index * 0.15f)
            val y = size.height * (0.05f + local * 0.6f)
            drawCircle(Sky.copy(alpha = 1f - local), radius = 4.dp.toPx(), center = Offset(x, y))
        }
    }
}

private const val DROPS = 3
private const val DROP_MILLIS = 800
