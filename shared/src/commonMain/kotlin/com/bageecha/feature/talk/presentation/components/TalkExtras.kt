@file:Suppress("MagicNumber")

package com.bageecha.feature.talk.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bageecha.feature.settings.domain.AppLanguage
import com.bageecha.resources.Res
import com.bageecha.resources.talk_photo_added
import com.bageecha.resources.talk_remove_photo
import com.bageecha.resources.talk_speak_in
import com.bageecha.resources.talk_speech_denied
import com.bageecha.resources.talk_speech_failed
import com.bageecha.resources.talk_speech_language
import com.bageecha.resources.talk_speech_no_language
import com.bageecha.resources.talk_speech_not_heard
import com.bageecha.ui.photo.rememberJpegBitmap
import com.bageecha.ui.speech.SpeechProblem
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import org.jetbrains.compose.resources.stringResource

/** The photo waiting to go with the next question, with a way to take it off. */
@Composable
fun AttachedPhotoRow(
    photo: ByteArray,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val added = stringResource(Res.string.talk_photo_added)
    val remove = stringResource(Res.string.talk_remove_photo)
    Row(
        modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        rememberJpegBitmap(photo)?.let { image ->
            Image(
                image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
            )
        }
        Text(
            added,
            style = MaterialTheme.typography.bodyMedium,
            color = Forest,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        IconButton(onClick = onRemove, modifier = Modifier.semantics { contentDescription = remove }) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = InkSoft)
        }
    }
}

/**
 * Which language the mic listens for, shown by its own name ("Speak in বাংলা"); tapping it lists the
 * languages this phone can turn into text. Kept apart from the app language, so the owner can use
 * the app in English and speak Bengali.
 */
@Composable
fun SpeechLanguagePicker(
    current: AppLanguage,
    options: List<AppLanguage>,
    onPick: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val title = stringResource(Res.string.talk_speech_language)
    Box(modifier) {
        TextButton(
            onClick = { open = true },
            modifier = Modifier.semantics { contentDescription = "$title: ${current.nativeName}" },
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Leaf, modifier = Modifier.size(Dimens.IconSmall))
            Text(
                stringResource(Res.string.talk_speak_in, current.nativeName),
                style = MaterialTheme.typography.labelMedium,
                color = Leaf,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = Leaf,
                modifier = Modifier.size(Dimens.IconSmall),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { language ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (language.nativeName == language.englishName) {
                                language.nativeName
                            } else {
                                "${language.nativeName} · ${language.englishName}"
                            },
                            color = if (language == current) Leaf else Forest,
                        )
                    },
                    onClick = {
                        open = false
                        onPick(language)
                    },
                )
            }
        }
    }
}

/** Why speaking the last question didn't work, and what to do instead. */
@Composable
fun SpeechProblemNote(
    problem: SpeechProblem,
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val text = when (problem) {
        SpeechProblem.NoPermission -> stringResource(Res.string.talk_speech_denied)
        SpeechProblem.LanguageMissing -> stringResource(Res.string.talk_speech_no_language, language.nativeName)
        SpeechProblem.NotHeard -> stringResource(Res.string.talk_speech_not_heard)
        SpeechProblem.Other -> stringResource(Res.string.talk_speech_failed)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = CareInk,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
