@file:Suppress("MagicNumber")

package com.bageecha.feature.talk.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.feature.talk.presentation.TalkUiState
import com.bageecha.feature.talk.presentation.components.AttachedPhotoRow
import com.bageecha.feature.talk.presentation.components.ChatBubble
import com.bageecha.feature.talk.presentation.components.SpeechLanguagePicker
import com.bageecha.feature.talk.presentation.components.SpeechProblemNote
import com.bageecha.feature.talk.presentation.components.TalkInputBar
import com.bageecha.feature.talk.presentation.components.TypingDots
import com.bageecha.resources.Res
import com.bageecha.resources.ai_short
import com.bageecha.resources.talk_ai_can_be_wrong
import com.bageecha.resources.talk_helper
import com.bageecha.resources.talk_languages
import com.bageecha.resources.talk_today
import com.bageecha.ui.components.AiBadge
import com.bageecha.ui.components.BackButton
import com.bageecha.ui.components.ChoiceChip
import com.bageecha.ui.components.PlantArt
import com.bageecha.ui.components.tone
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Line
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.stringResource

/**
 * Ask the plant helper about one plant: type, tap a ready question, add a photo or, where [canTalk],
 * speak in one of [speechLanguages]. Gemini answers in the language the owner uses.
 */
@Composable
fun TalkScreen(
    state: TalkUiState,
    canTalk: Boolean,
    onBack: () -> Unit,
    onAsk: (String) -> Unit,
    onDraftChanged: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onMicTapped: () -> Unit,
    onAddPhoto: (() -> Unit)? = null,
    onRemovePhoto: () -> Unit = {},
    speechLanguages: List<AppLanguage> = emptyList(),
    onSpeechLanguagePicked: (AppLanguage) -> Unit = {},
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text, state.isTyping) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }
    Column(Modifier.fillMaxSize().background(Paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        TalkHeader(state, onBack)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(Dimens.Gap16),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            item(key = "day") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(Res.string.talk_today),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft,
                        modifier = Modifier.background(Line, Shapes.Pill).padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
            items(state.messages, key = { it.id }) { message -> ChatBubble(message, onRetry, Modifier.animateItem()) }
            if (state.isTyping) item(key = "typing") { TypingDots() }
        }
        TalkFooter(
            state = state,
            canTalk = canTalk,
            actions = FooterActions(
                onAsk = onAsk,
                onDraftChanged = onDraftChanged,
                onSend = onSend,
                onMicTapped = onMicTapped,
                onAddPhoto = onAddPhoto,
                onRemovePhoto = onRemovePhoto,
                onSpeechLanguagePicked = onSpeechLanguagePicked,
            ),
            speechLanguages = speechLanguages,
        )
    }
}

@Composable
private fun TalkHeader(
    state: TalkUiState,
    onBack: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        BackButton(onClick = onBack)
        Box(Modifier.size(46.dp).background(state.plantKind.tone, CircleShape), contentAlignment = Alignment.Center) {
            PlantArt(state.plantKind, size = 40.dp)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.talk_helper, state.plantName),
                    style = MaterialTheme.typography.titleMedium,
                    color = Forest,
                )
                AiBadge(stringResource(Res.string.ai_short))
            }
            Text(stringResource(Res.string.talk_languages), style = MaterialTheme.typography.bodySmall, color = InkSoft)
        }
    }
}

/** What the owner can do in the footer, kept together so the footer takes few parameters. */
@Suppress("LongParameterList") // One callback per action, like the screen itself.
private class FooterActions(
    val onAsk: (String) -> Unit,
    val onDraftChanged: (String) -> Unit,
    val onSend: () -> Unit,
    val onMicTapped: () -> Unit,
    val onAddPhoto: (() -> Unit)?,
    val onRemovePhoto: () -> Unit,
    val onSpeechLanguagePicked: (AppLanguage) -> Unit,
)

@Composable
private fun TalkFooter(
    state: TalkUiState,
    canTalk: Boolean,
    actions: FooterActions,
    speechLanguages: List<AppLanguage>,
) {
    Column(
        Modifier.fillMaxWidth().background(Card.copy(alpha = 0.6f)).padding(vertical = Dimens.Gap12),
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap8),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimens.Gap16),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap8),
        ) {
            items(state.quickQuestions) { question ->
                ChoiceChip(text = question, selected = false, onClick = { actions.onAsk(question) })
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.Gap16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.talk_ai_can_be_wrong),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                modifier = Modifier.weight(1f),
            )
            if (canTalk && speechLanguages.size > 1) {
                SpeechLanguagePicker(state.speechLanguage, speechLanguages, actions.onSpeechLanguagePicked)
            }
        }
        state.speechProblem?.let { problem ->
            SpeechProblemNote(problem, state.speechLanguage, Modifier.padding(horizontal = Dimens.Gap16))
        }
        state.attachedPhoto?.let { photo ->
            AttachedPhotoRow(photo, actions.onRemovePhoto, Modifier.padding(horizontal = Dimens.Gap16))
        }
        TalkInputBar(
            draft = state.draft,
            isListening = state.isListening,
            heard = state.heard,
            canTalk = canTalk,
            onDraftChanged = actions.onDraftChanged,
            onSend = actions.onSend,
            onMicTapped = actions.onMicTapped,
            modifier = Modifier.padding(horizontal = Dimens.Gap16),
            hasPhoto = state.attachedPhoto != null,
            onAddPhoto = actions.onAddPhoto,
        )
    }
}
