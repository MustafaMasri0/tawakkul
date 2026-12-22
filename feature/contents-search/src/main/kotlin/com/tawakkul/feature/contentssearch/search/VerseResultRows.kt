package com.tawakkul.feature.contentssearch.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.quran.surahName
import com.tawakkul.feature.contentssearch.R
import com.tawakkul.feature.contentssearch.recents.jump

internal fun LazyListScope.results(
    results: SearchResults,
    surahs: List<Surah>,
    translationName: String,
    onJump: (ReaderRoute) -> Unit,
) {
    verses(results.arabic, ARABIC_KEY, surahs, onJump) { stringResource(R.string.contentssearch_arabic_text) }
    if (results.arabic.complete) {
        verses(results.translation, TRANSLATION_KEY, surahs, onJump) { translationName }
    }
}

private fun LazyListScope.verses(
    results: VerseResults,
    key: String,
    surahs: List<Surah>,
    onJump: (ReaderRoute) -> Unit,
    source: @Composable () -> String,
) {
    if (results.count == 0) return
    item(key = key) {
        val count = pluralStringResource(R.plurals.contentssearch_verses, results.count, localizedNumber(results.count))
        SectionHeader(count + stringResource(R.string.contentssearch_separator) + source())
    }
    itemsIndexed(results.matches, key = { _, match -> "$key${match.verse.key}" }) { index, match ->
        ResultItem(
            match = match,
            surah = surahs[match.verse.key.surah - 1],
            index = index,
            count = results.count,
            onClick = { onJump(match.jump()) },
        )
    }
}

@Composable
private fun ResultItem(match: VerseMatch, surah: Surah, index: Int, count: Int, onClick: () -> Unit) {
    val verse = match.verse
    val reference = match.reference(surah)
    val label = stringResource(R.string.contentssearch_result_label, reference, localizedNumber(verse.page))
    val spoken = listOfNotNull(label, verse.textUthmani, match.translation?.text).joinToString(". ")
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = {
            val spacing = dimensionResource(R.dimen.contentssearch_verse_spacing)
            Column {
                MatchedVerse(match = match, modifier = Modifier.fillMaxWidth().padding(top = spacing))
                match.translation?.let { MatchedLine(it, Modifier.padding(top = spacing)) }
            }
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(reference)
            Text(
                text = stringResource(R.string.contentssearch_page_title, localizedNumber(verse.page)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VerseMatch.reference(surah: Surah): String {
    val range = translation?.range
    return if (range == null || range.firstAyah == range.lastAyah) {
        stringResource(R.string.contentssearch_verse, surahName(surah), localizedNumber(verse.key.ayah))
    } else {
        stringResource(
            R.string.contentssearch_verse_range,
            surahName(surah),
            localizedNumber(range.firstAyah),
            localizedNumber(range.lastAyah),
        )
    }
}

@Composable
private fun MatchedLine(translation: MatchedTranslation, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    var excerpt by remember(translation) { mutableStateOf(translation.excerpt()) }
    val text = remember(excerpt, tint) {
        buildAnnotatedString {
            append(excerpt.text)
            excerpt.matches.forEach { addStyle(SpanStyle(color = tint), it.first, it.last + 1) }
        }
    }
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics { },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = EXCERPT_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout ->
            val visibleEnd = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
            if (!excerpt.showsMatch(visibleEnd) && excerpt.canStartCloser) {
                excerpt = translation.excerpt(excerpt.closerStep())
            }
        },
    )
}

private const val EXCERPT_LINES = 4
private const val ARABIC_KEY = "arabic"
private const val TRANSLATION_KEY = "translation"
