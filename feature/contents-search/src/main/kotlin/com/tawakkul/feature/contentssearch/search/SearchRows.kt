package com.tawakkul.feature.contentssearch.search

import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.quran.MadaniV1Fonts
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R

@Composable
internal fun GoToItem(
    row: GoToRow,
    surahs: List<Surah>,
    icon: Int,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = modifier,
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        leadingContent = { Icon(painter = painterResource(icon), contentDescription = null) },
        supportingContent = { Text(row.details(surahs)) },
    ) {
        Text(row.title())
    }
}

@Composable
private fun GoToRow.title(): String = when (this) {
    is GoToRow.OpenSurah -> stringResource(R.string.contentssearch_surah_title, surahName(surah))
    is GoToRow.OpenVerse -> stringResource(R.string.contentssearch_verse, surahName(surah), localizedNumber(ayah))
    is GoToRow.OpenPage -> stringResource(R.string.contentssearch_page_title, localizedNumber(summary.page))
    is GoToRow.OpenJuz -> stringResource(R.string.contentssearch_juz_number, localizedNumber(juz.number))
}

@Composable
private fun GoToRow.details(surahs: List<Surah>): String {
    val separator = stringResource(R.string.contentssearch_separator)
    return when (this) {
        is GoToRow.OpenSurah -> listOf(
            localizedNumber(surah.number),
            pluralStringResource(R.plurals.contentssearch_verses, surah.verseCount, localizedNumber(surah.verseCount)),
            stringResource(R.string.contentssearch_page_number, localizedNumber(surah.firstPage)),
        )

        is GoToRow.OpenVerse -> when (note) {
            VerseNote.CountedFromStart -> listOf(
                stringResource(
                    R.string.contentssearch_counted_from_start,
                    localizedNumber(surahs.verseNumber(surah, ayah)),
                ),
            )

            VerseNote.LastOfSurah -> listOf(
                stringResource(R.string.contentssearch_last_verse_of_surah),
                stringResource(R.string.contentssearch_page_number, localizedNumber(page)),
            )

            null -> listOf(stringResource(R.string.contentssearch_page_number, localizedNumber(page)))
        }

        is GoToRow.OpenPage -> {
            val first = surahName(surahs[summary.ranges.first().surah - 1])
            listOf(
                if (summary.ranges.size > 1) stringResource(R.string.contentssearch_surah_and_after, first) else first,
                stringResource(R.string.contentssearch_juz_number, localizedNumber(summary.juz)),
            )
        }

        is GoToRow.OpenJuz -> listOf(
            stringResource(
                R.string.contentssearch_from_verse,
                surahName(surahs[juz.start.surah - 1]),
                localizedNumber(juz.start.ayah),
            ),
            stringResource(R.string.contentssearch_page_number, localizedNumber(juz.page)),
        )
    }.joinToString(separator)
}

private fun List<Surah>.verseNumber(surah: Surah, ayah: Int): Int =
    take(surah.number - 1).sumOf(Surah::verseCount) + ayah

@Composable
internal fun MatchedVerse(match: VerseMatch, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val page = match.verse.page
    val family = remember(page) { MadaniV1Fonts.pageFontFamily(page, context.assets) }
    val density = LocalDensity.current
    val fontSize = with(density) {
        (dimensionResource(R.dimen.contentssearch_verse_text_size) * MadaniV1Fonts.textScale(page)).toSp()
    }
    val lineHeight = with(density) { dimensionResource(R.dimen.contentssearch_verse_line_height).toSp() }
    val tint = MaterialTheme.colorScheme.primary
    val text = remember(match, tint) {
        buildAnnotatedString {
            append(RIGHT_TO_LEFT_OVERRIDE)
            match.words.forEachIndexed { index, word ->
                if (index > 0) append(' ')
                if (word.matched) withStyle(SpanStyle(color = tint)) { append(word.glyph) } else append(word.glyph)
            }
            append(POP_DIRECTIONAL_FORMATTING)
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            modifier = modifier.clearAndSetSemantics { },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = family,
                fontSize = fontSize,
                lineHeight = lineHeight,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None),
            ),
        )
    }
}

private const val RIGHT_TO_LEFT_OVERRIDE = '\u202E'
private const val POP_DIRECTIONAL_FORMATTING = '\u202C'
