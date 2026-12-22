@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.resources.Res
import com.bageecha.resources.action_back
import com.bageecha.resources.app_name
import com.bageecha.resources.plant_wilted
import com.bageecha.resources.settings_sign_out
import com.bageecha.resources.state_ai_soon_body
import com.bageecha.resources.state_ai_soon_title
import com.bageecha.resources.state_failed_body
import com.bageecha.resources.state_failed_title
import com.bageecha.resources.state_opening
import com.bageecha.resources.state_retry
import com.bageecha.resources.state_save_failed
import com.bageecha.resources.state_try_again
import com.bageecha.ui.motion.bob
import com.bageecha.ui.motion.motionEnabled
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.ForestFill
import com.bageecha.ui.theme.ForestRaised
import com.bageecha.ui.theme.Ink
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.LeafWash
import com.bageecha.ui.theme.Lime
import com.bageecha.ui.theme.MintInk
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val SkeletonBase = Color(0xFFE6EBE3)
private val SkeletonShine = Color(0xFFF1F4EE)
private val SkeletonDarkShine = Color(0xFF2A6650)
private val DangerWash = Color(0xFFFCE8E6)
private val DangerInk = Color(0xFF8C1D18)

/**
 * A placeholder block that shimmers while real content loads. Shaped like the content it stands
 * for, so nothing jumps when the data arrives. Still when the phone asks for less motion.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = Shapes.Small,
    onDark: Boolean = false,
) {
    val base = if (onDark) ForestRaised else SkeletonBase
    val shine = if (onDark) SkeletonDarkShine else SkeletonShine
    val brush = if (motionEnabled()) {
        val x by rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = -400f,
            targetValue = 800f,
            animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmerX",
        )
        Brush.linearGradient(listOf(base, shine, base), start = Offset(x, 0f), end = Offset(x + 400f, 0f))
    } else {
        Brush.linearGradient(listOf(base, base))
    }
    Box(modifier.clip(shape).background(brush))
}

/**
 * The empty and error screens' shared layout: a picture on a soft green tile, a title, one line on
 * what goes here or what went wrong, and up to two buttons.
 */
@Composable
fun StatePanel(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primaryLabel: String? = null,
    onPrimary: () -> Unit = {},
    primaryIcon: ImageVector? = null,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    art: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap14),
    ) {
        Box(
            Modifier.size(148.dp).bob().background(LeafWash, Shapes.Card),
            contentAlignment = Alignment.Center,
        ) { art() }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = Forest,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp).padding(top = Dimens.Gap6),
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        if (primaryLabel != null) {
            PrimaryButton(onClick = onPrimary, modifier = Modifier.fillMaxWidth().padding(top = Dimens.Gap6)) {
                primaryIcon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(Dimens.Icon)) }
                Text(primaryLabel)
            }
        }
        if (secondaryLabel != null) {
            SecondaryButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) { Text(secondaryLabel) }
        }
    }
}

/** A large line icon for [StatePanel]. */
@Composable
fun StateIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = Forest, modifier = Modifier.size(64.dp))
}

enum class BannerTone { Offline, Problem }

/** A calm message across the top of a screen: offline, or a problem the person can act on. */
@Composable
fun StatusBanner(
    text: String,
    tone: BannerTone,
    modifier: Modifier = Modifier,
) {
    val look = when (tone) {
        BannerTone.Offline -> BannerLook(CareWash, CareInk, Icons.Rounded.WifiOff, CareInk)
        BannerTone.Problem -> BannerLook(DangerWash, DangerInk, Icons.Rounded.ErrorOutline, Danger)
    }
    Row(
        modifier
            .fillMaxWidth()
            .background(look.wash, Shapes.Tile)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        Icon(look.icon, contentDescription = null, tint = look.tint, modifier = Modifier.size(Dimens.Icon))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = look.ink)
    }
}

private data class BannerLook(val wash: Color, val ink: Color, val icon: ImageVector, val tint: Color)

/**
 * Shown on the AI screens (health check, plant helper) until the on-phone plant model ships, so
 * nothing on them pretends to work.
 */
@Composable
fun AiComingSoon(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        StatePanel(
            title = stringResource(Res.string.state_ai_soon_title),
            body = stringResource(Res.string.state_ai_soon_body),
            primaryLabel = stringResource(Res.string.action_back),
            onPrimary = onBack,
        ) { StateIcon(Icons.Rounded.AutoAwesome) }
    }
}

/** For errors the app can't fix by itself: plain words, a way to retry and, where given, a way out. */
@Composable
fun LoadFailedPanel(
    onRetry: () -> Unit,
    onSignOut: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    StatePanel(
        title = stringResource(Res.string.state_failed_title),
        body = stringResource(Res.string.state_failed_body),
        modifier = modifier,
        primaryLabel = stringResource(Res.string.state_try_again),
        onPrimary = onRetry,
        primaryIcon = Icons.Rounded.Refresh,
        secondaryLabel = onSignOut?.let { stringResource(Res.string.settings_sign_out) },
        onSecondary = { onSignOut?.invoke() },
    ) { WiltedPlant() }
}

/** A drooping plant in its pot, for things that went wrong. */
@Composable
fun WiltedPlant() {
    Image(painterResource(Res.drawable.plant_wilted), contentDescription = null, modifier = Modifier.size(112.dp))
}

/** The first moment after launch, while Firebase says who is signed in. */
@Composable
fun OpeningScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ForestRaised, ForestFill)))
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Gap16, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.size(132.dp).bob().background(Color.White.copy(alpha = 0.08f), Shapes.Card),
            contentAlignment = Alignment.Center,
        ) { PlantArt(PlantKind.Money, size = 104.dp, swaying = true) }
        Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text(stringResource(Res.string.state_opening), style = MaterialTheme.typography.bodyMedium, color = MintInk)
    }
}

/** A short message at the bottom when the cloud refused a change, with a way to send it again. */
@Composable
fun SaveProblemToast(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .softShadow(Shapes.Tile)
            .background(Ink, Shapes.Tile)
            .padding(start = Dimens.Gap16, end = Dimens.Gap4, top = Dimens.Gap4, bottom = Dimens.Gap4)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.state_save_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(Res.string.state_retry), color = Lime, style = MaterialTheme.typography.labelLarge)
        }
    }
}
