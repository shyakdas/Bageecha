package com.bageecha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Shadow
import com.bageecha.ui.theme.Shapes

/** A soft, green-tinted shadow like the prototype's cards. */
fun Modifier.softShadow(shape: Shape = Shapes.Card, elevation: Dp = Dimens.Elevation): Modifier = shadow(
    elevation = elevation,
    shape = shape,
    ambientColor = Shadow.copy(alpha = AMBIENT_ALPHA),
    spotColor = Shadow.copy(alpha = SPOT_ALPHA),
)

/** A rounded card (white, or deep green-grey in the dark theme) with the soft shadow. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    color: Color = Card,
    shape: Shape = Shapes.Card,
    contentPadding: Dp = Dimens.Gap16,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .softShadow(shape)
            .background(color, shape)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

private const val AMBIENT_ALPHA = 0.08f
private const val SPOT_ALPHA = 0.22f
