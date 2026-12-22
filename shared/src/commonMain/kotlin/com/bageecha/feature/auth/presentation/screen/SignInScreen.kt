@file:Suppress("MagicNumber")

package com.bageecha.feature.auth.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.feature.auth.domain.SignInProblem
import com.bageecha.feature.auth.presentation.SignInUiState
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.resources.Res
import com.bageecha.resources.signin_country_code
import com.bageecha.resources.signin_error
import com.bageecha.resources.signin_google
import com.bageecha.resources.signin_or
import com.bageecha.resources.signin_phone_hint
import com.bageecha.resources.signin_phone_label
import com.bageecha.resources.signin_problem_not_set_up
import com.bageecha.resources.signin_problem_too_many
import com.bageecha.resources.signin_problem_wrong_code
import com.bageecha.resources.signin_send_code
import com.bageecha.resources.signin_subtitle
import com.bageecha.resources.signin_terms
import com.bageecha.resources.signin_title
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.BannerTone
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.components.SecondaryButton
import com.bageecha.ui.components.StatusBanner
import com.bageecha.ui.motion.riseIn
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Phone number first, with Google as the other way in. */
@Composable
fun SignInScreen(
    state: SignInUiState,
    onBack: () -> Unit,
    onPhoneChanged: (String) -> Unit,
    onSendCode: () -> Unit,
    onSignInWithGoogle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap16),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            BackButton(onClick = onBack)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(96.dp).background(LeafWash, CircleShape), contentAlignment = Alignment.Center) {
                PlantArt(PlantKind.Herbs, size = 84.dp, swaying = true)
            }
        }
        SignInTitle(Modifier.riseIn(0))
        PhoneField(state, onPhoneChanged, onSendCode, Modifier.riseIn(1))
        state.problem?.let { problem -> StatusBanner(stringResource(problem.message), BannerTone.Problem) }
        PrimaryButton(onClick = onSendCode, enabled = state.canSendCode, modifier = Modifier.fillMaxWidth().riseIn(2)) {
            if (state.isBusy) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(stringResource(Res.string.signin_send_code))
            }
        }
        OrDivider(Modifier.riseIn(3))
        ProviderButton(
            mark = "G",
            label = stringResource(Res.string.signin_google),
            onClick = onSignInWithGoogle,
            modifier = Modifier.fillMaxWidth().riseIn(4),
        )
        Spacer(Modifier.height(Dimens.Gap24))
        Text(
            text = stringResource(Res.string.signin_terms),
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SignInTitle(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(
            stringResource(Res.string.signin_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Forest,
            modifier = Modifier.asHeading(),
        )
        Text(stringResource(Res.string.signin_subtitle), style = MaterialTheme.typography.bodyLarge, color = InkSoft)
    }
}

@Composable
private fun PhoneField(
    state: SignInUiState,
    onPhoneChanged: (String) -> Unit,
    onSendCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.Gap8)) {
        Text(
            stringResource(Res.string.signin_phone_label),
            style = MaterialTheme.typography.labelMedium,
            color = InkSoft,
        )
        OutlinedTextField(
            value = state.phoneNumber,
            onValueChange = onPhoneChanged,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = Ink),
            placeholder = { Text(stringResource(Res.string.signin_phone_hint), color = InkMuted) },
            leadingIcon = { CountryCode() },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSendCode() }),
            shape = Shapes.Tile,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Card,
                unfocusedContainerColor = Card,
                focusedBorderColor = Leaf,
                unfocusedBorderColor = Outline,
                cursorColor = Leaf,
            ),
        )
    }
}

@Composable
private fun CountryCode() {
    Text(
        text = stringResource(Res.string.signin_country_code),
        style = MaterialTheme.typography.labelMedium,
        color = Forest,
        modifier = Modifier
            .padding(start = Dimens.Gap8)
            .background(LeafWash, Shapes.Small)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun OrDivider(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = Line)
        Text(
            text = stringResource(Res.string.signin_or),
            style = MaterialTheme.typography.bodySmall,
            color = InkSoft,
            modifier = Modifier.padding(horizontal = Dimens.Gap12),
        )
        HorizontalDivider(Modifier.weight(1f), color = Line)
    }
}

/** A provider button with a simple letter mark. */
@Composable
private fun ProviderButton(
    mark: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecondaryButton(onClick = onClick, modifier = modifier.height(Dimens.ButtonHeight)) {
        Box(
            Modifier.size(26.dp).border(1.dp, Outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(mark, style = MaterialTheme.typography.labelMedium, color = Forest)
        }
        Text(label)
    }
}

/** The sentence for each sign-in problem. */
val SignInProblem.message: StringResource
    get() = when (this) {
        SignInProblem.WrongCode -> Res.string.signin_problem_wrong_code
        SignInProblem.TooManyTries -> Res.string.signin_problem_too_many
        SignInProblem.NotSetUp -> Res.string.signin_problem_not_set_up
        SignInProblem.Cancelled, SignInProblem.Other -> Res.string.signin_error
    }
