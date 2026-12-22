@file:Suppress("MagicNumber")

package com.bageecha.feature.appupdate.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.resources.Res
import com.bageecha.resources.force_update_body
import com.bageecha.resources.force_update_button
import com.bageecha.resources.force_update_no_store_link
import com.bageecha.resources.force_update_title
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * Blocks the app when this build is no longer supported (see CheckForceUpdateUseCase). There is no
 * way past it except updating. With no [storeUrl] the button is replaced by a hint to open the store.
 */
@Composable
fun ForceUpdateScreen(
    storeUrl: String?,
    modifier: Modifier = Modifier,
    onShown: () -> Unit = {},
    onUpdateClick: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(Unit) { onShown() }
    Box(
        modifier = modifier.fillMaxSize().background(Paper).safeDrawingPadding().padding(Dimens.Gap24),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = ContentWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            Box(
                Modifier.size(IconBox).background(LeafWash, Shapes.Card),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Forest)
            }
            Text(
                text = stringResource(Res.string.force_update_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                color = Forest,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.force_update_body),
                style = MaterialTheme.typography.bodyLarge,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
            if (storeUrl != null) {
                PrimaryButton(
                    onClick = {
                        onUpdateClick()
                        uriHandler.openUri(storeUrl)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.Gap16),
                ) {
                    Text(stringResource(Res.string.force_update_button))
                }
            } else {
                Text(
                    text = stringResource(Res.string.force_update_no_store_link),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private val ContentWidth = 420.dp
private val IconBox = 72.dp
