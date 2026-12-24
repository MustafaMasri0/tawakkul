package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.tawakkul.core.designsystem.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NumberCookie(number: Int, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val size = dimensionResource(R.dimen.designsystem_number_size)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .square(size)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(if (highlighted) colors.primary else colors.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = localizedNumber(number),
            style = MaterialTheme.typography.labelLarge,
            color = if (highlighted) colors.onPrimary else colors.onSurface,
        )
    }
}

private fun Modifier.square(minSize: Dp) = layout { measurable, constraints ->
    val side = maxOf(
        minSize.roundToPx(),
        measurable.maxIntrinsicWidth(constraints.maxHeight),
        measurable.maxIntrinsicHeight(constraints.maxWidth),
    )
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}
