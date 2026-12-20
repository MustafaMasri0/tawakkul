package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.MadaniV1Fonts
import com.tawakkul.feature.contentssearch.R

@Composable
@ReadOnlyComposable
internal fun isArabicUi(): Boolean = LocalConfiguration.current.locales[0].language == ARABIC

@Composable
@ReadOnlyComposable
internal fun surahName(surah: Surah): String = if (isArabicUi()) surah.nameArabic else surah.nameEnglish

@Composable
internal fun SurahNameGlyph(surah: Surah, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val family = remember(assets) { MadaniV1Fonts.surahNamesFontFamily(assets) }
    Text(
        text = MadaniV1Fonts.surahNameGlyph(surah.number),
        modifier = modifier.semantics { contentDescription = surah.nameArabic },
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = family),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NumberCookie(number: Int, highlighted: Boolean, modifier: Modifier = Modifier) {
    val size = dimensionResource(R.dimen.contentssearch_number_size)
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .square(size)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(if (highlighted) colors.primary else colors.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.contentssearch_number, number),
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

private const val ARABIC = "ar"
