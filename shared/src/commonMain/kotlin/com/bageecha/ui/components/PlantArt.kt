@file:Suppress("MagicNumber")

package com.bageecha.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bageecha.feature.garden.domain.model.PlantKind
import com.bageecha.resources.Res
import com.bageecha.resources.kind_fern
import com.bageecha.resources.kind_herbs
import com.bageecha.resources.kind_hibiscus
import com.bageecha.resources.kind_jasmine
import com.bageecha.resources.kind_money
import com.bageecha.resources.kind_rose
import com.bageecha.resources.kind_tulsi
import com.bageecha.resources.plant_fern
import com.bageecha.resources.plant_herbs
import com.bageecha.resources.plant_hibiscus
import com.bageecha.resources.plant_jasmine
import com.bageecha.resources.plant_money
import com.bageecha.resources.plant_rose
import com.bageecha.resources.plant_tulsi
import com.bageecha.ui.motion.sway
import com.bageecha.ui.theme.ToneFern
import com.bageecha.ui.theme.ToneHerbs
import com.bageecha.ui.theme.ToneHibiscus
import com.bageecha.ui.theme.ToneJasmine
import com.bageecha.ui.theme.ToneMoney
import com.bageecha.ui.theme.ToneRose
import com.bageecha.ui.theme.ToneTulsi
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

/** A drawn potted plant. Decorative: the plant's name is always shown next to it. */
@Composable
fun PlantArt(
    kind: PlantKind,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    swaying: Boolean = false,
) {
    Image(
        painter = painterResource(kind.drawable),
        contentDescription = null,
        modifier = modifier
            .size(size)
            .then(if (swaying) Modifier.sway() else Modifier),
    )
}

val PlantKind.drawable: DrawableResource
    get() = when (this) {
        PlantKind.Money -> Res.drawable.plant_money
        PlantKind.Hibiscus -> Res.drawable.plant_hibiscus
        PlantKind.Tulsi -> Res.drawable.plant_tulsi
        PlantKind.Rose -> Res.drawable.plant_rose
        PlantKind.Fern -> Res.drawable.plant_fern
        PlantKind.Jasmine -> Res.drawable.plant_jasmine
        PlantKind.Herbs -> Res.drawable.plant_herbs
    }

/** The soft tile colour behind each kind of plant. */
val PlantKind.tone: Color
    get() = when (this) {
        PlantKind.Money -> ToneMoney
        PlantKind.Hibiscus -> ToneHibiscus
        PlantKind.Tulsi -> ToneTulsi
        PlantKind.Rose -> ToneRose
        PlantKind.Fern -> ToneFern
        PlantKind.Jasmine -> ToneJasmine
        PlantKind.Herbs -> ToneHerbs
    }

/** The kind's everyday name, for pickers and screen readers. */
val PlantKind.nameRes: StringResource
    get() = when (this) {
        PlantKind.Money -> Res.string.kind_money
        PlantKind.Hibiscus -> Res.string.kind_hibiscus
        PlantKind.Tulsi -> Res.string.kind_tulsi
        PlantKind.Rose -> Res.string.kind_rose
        PlantKind.Fern -> Res.string.kind_fern
        PlantKind.Jasmine -> Res.string.kind_jasmine
        PlantKind.Herbs -> Res.string.kind_herbs
    }
