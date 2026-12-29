package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import com.tawakkul.core.designsystem.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StarMark(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = dimensionResource(R.dimen.designsystem_star_inline),
    color: Color = MaterialTheme.colorScheme.tertiary,
) {
    val described = contentDescription?.let { Modifier.semantics { this.contentDescription = it } } ?: Modifier
    Box(modifier.then(described).size(size).background(color, EightPointStar.toShape()))
}

internal val EightPointStar = RoundedPolygon.star(
    numVerticesPerRadius = 8,
    innerRadius = 0.765f,
    rounding = CornerRounding(0.12f),
    innerRounding = CornerRounding(0.06f),
).normalized()

internal val CounterCookie = RoundedPolygon.star(
    numVerticesPerRadius = 8,
    innerRadius = 0.88f,
    rounding = CornerRounding(0.5f),
).normalized()
