package com.bageecha.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bageecha.resources.Res
import com.bageecha.resources.notifications_off_body
import com.bageecha.resources.notifications_turn_on
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.Leaf
import org.jetbrains.compose.resources.stringResource

/** Says the phone has Bageecha's notifications off, with a button to turn them on. */
@Composable
fun NotificationsOffNote(
    onTurnOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = CareInk)
        Text(
            stringResource(Res.string.notifications_off_body),
            style = MaterialTheme.typography.bodySmall,
            color = Ink,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onTurnOn) {
            Text(
                stringResource(Res.string.notifications_turn_on),
                style = MaterialTheme.typography.labelLarge,
                color = Leaf,
            )
        }
    }
}
