@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.tips.domain.TipId
import com.bageecha.feature.tips.presentation.coachTarget
import com.bageecha.navigation.MainTab
import com.bageecha.ui.motion.gentleSpring
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.OnLime
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The floating deep-green bar. The picked tab grows into a lime pill with its name. */
@Composable
fun BottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Dimens.BottomBarHeight)
            .softShadow(Shapes.Card, 14.dp)
            .background(ForestFill, Shapes.Card)
            .padding(horizontal = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            BottomBarItem(tab = tab, selected = tab == selected, onClick = { onSelect(tab) })
        }
    }
}

@Composable
private fun RowScope.BottomBarItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(tab.label)
    val weight by animateFloatAsState(if (selected) 1.5f else 1f, gentleSpring(), label = "tabWeight")
    val background by animateColorAsState(if (selected) Lime else Color.Transparent, label = "tabBackground")
    Row(
        modifier = Modifier
            .weight(weight)
            .height(48.dp)
            .background(background, Shapes.Tile)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .then(tab.tipId?.takeIf { !selected }?.let { Modifier.coachTarget(it, onClick) } ?: Modifier)
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            tab.icon,
            contentDescription = null,
            tint = if (selected) OnLime else MintInk,
            modifier = Modifier.size(Dimens.Icon),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OnLime,
                maxLines = 1,
                modifier = Modifier.padding(start = Dimens.Gap8),
            )
        }
    }
}

/** The first-run tip that can point at this tab, if any. */
private val MainTab.tipId: TipId?
    get() = when (this) {
        MainTab.Today -> TipId.TabToday
        MainTab.Garden -> TipId.TabGarden
        MainTab.Reminders -> TipId.TabReminders
        MainTab.Settings -> null
    }
