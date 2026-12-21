@file:Suppress("MagicNumber")

package com.bageecha.feature.auth.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.presentation.CodeKey
import com.bageecha.feature.auth.presentation.VerifyCodeUiState
import com.bageecha.feature.auth.presentation.components.CodeBoxes
import com.bageecha.feature.auth.presentation.components.CodeKeypad
import com.bageecha.resources.Res
import com.bageecha.resources.code_change_number
import com.bageecha.resources.code_from_messages
import com.bageecha.resources.code_resend
import com.bageecha.resources.code_resend_in
import com.bageecha.resources.code_subtitle
import com.bageecha.resources.code_tap_to_fill
import com.bageecha.resources.code_title
import com.bageecha.resources.code_verify
import com.bageecha.resources.code_verify_continue
import com.bageecha.resources.signin_error
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.softShadow
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/** The 6-digit code step, with the prototype's own number pad and the "Code from Messages" chip. */
@Composable
fun VerifyCodeScreen(
    state: VerifyCodeUiState,
    onBack: () -> Unit,
    onKey: (CodeKey) -> Unit,
    onUseSuggestedCode: () -> Unit,
    onResend: () -> Unit,
    onVerify: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Paper).systemBarsPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
        ) {
            BackButton(onClick = onBack)
            Column(Modifier.riseIn(0), verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
                Text(
                    stringResource(Res.string.code_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Forest,
                )
                SubtitleWithNumber(formatPhone(state.phoneNumber))
            }
            CodeBoxes(state.code, Modifier.riseIn(1))
            if (state.showError) {
                Text(
                    stringResource(Res.string.signin_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Danger,
                )
            }
            ResendRow(state.secondsLeft, onResend, onBack, Modifier.riseIn(2))
            VerifyButton(state, onVerify, Modifier.riseIn(3))
            Spacer(Modifier.weight(1f))
            CodeKeypad(onKey = onKey, modifier = Modifier.riseIn(4))
        }
        AnimatedVisibility(
            visible = state.suggestedCode != null,
            enter = slideInVertically { -it * 2 },
            exit = slideOutVertically { -it * 2 } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = Dimens.Gap8),
        ) {
            SmsSuggestion(code = state.suggestedCode.orEmpty(), onClick = onUseSuggestedCode)
        }
    }
}

@Composable
private fun SubtitleWithNumber(number: String) {
    val template = stringResource(Res.string.code_subtitle, "\u0000")
    val (before, after) = template.split("\u0000").let { it.first() to it.getOrElse(1) { "" } }
    Text(
        text = buildAnnotatedString {
            append(before)
            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Ink)) { append(number) }
            append(after)
        },
        style = MaterialTheme.typography.bodyLarge,
        color = InkSoft,
    )
}

@Composable
private fun ResendRow(
    secondsLeft: Int,
    onResend: () -> Unit,
    onChangeNumber: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (secondsLeft > 0) {
            Text(
                text = stringResource(Res.string.code_resend_in, secondsLeft.toString().padStart(2, '0')),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
            )
        } else {
            TextButton(onClick = onResend) { Text(stringResource(Res.string.code_resend), color = Leaf) }
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onChangeNumber) { Text(stringResource(Res.string.code_change_number), color = Leaf) }
    }
}

@Composable
private fun VerifyButton(
    state: VerifyCodeUiState,
    onVerify: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryButton(onClick = onVerify, enabled = state.isComplete, modifier = modifier.fillMaxWidth()) {
        when {
            state.isVerifying -> CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )

            state.isComplete -> {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(stringResource(Res.string.code_verify_continue))
            }

            else -> Text(stringResource(Res.string.code_verify))
        }
    }
}

@Composable
private fun SmsSuggestion(
    code: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding).fillMaxWidth().softShadow(Shapes.Tile),
        shape = Shapes.Tile,
        color = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(Dimens.Gap12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            Box(Modifier.size(40.dp).background(LeafWash, Shapes.Small), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, tint = Leaf)
            }
            Column {
                Text(
                    stringResource(Res.string.code_from_messages),
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                )
                Text(
                    stringResource(Res.string.code_tap_to_fill, code),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                )
            }
        }
    }
}

/** 9876543210 -> +91 98765 43210 */
internal fun formatPhone(digits: String): String =
    if (digits.length == PHONE_LENGTH) "+91 ${digits.take(HALF)} ${digits.drop(HALF)}" else "+91 $digits"

private const val PHONE_LENGTH = 10
private const val HALF = 5
