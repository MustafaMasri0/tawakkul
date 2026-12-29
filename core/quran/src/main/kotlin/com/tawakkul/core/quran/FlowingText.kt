package com.tawakkul.core.quran

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange

@Composable
fun FlowingPageText(
    content: MushafPageContent,
    style: QuranTextStyle,
    onPosition: (FlowPositions) -> Unit,
    modifier: Modifier = Modifier,
    highlights: Set<VerseKey> = emptySet(),
    highlightedBasmala: Int? = null,
    recitedWords: () -> WordRange? = { null },
    interaction: PageInteraction? = null,
) {
    val blocks = remember(content.page) { content.page.flowBlocks() }
    val position by rememberUpdatedState(onPosition)
    FlowBox(blocks, content.number, style, justified = true, modifier) { layout ->
        LaunchedEffect(layout) { position(FlowPositions(content.number, layout)) }
        FlowGlyphs(layout, highlights, highlightedBasmala, recitedWords, Modifier.pageGestures(layout, interaction))
        VerseSemantics(content, content.page.verses, layout, interaction?.verseActions.orEmpty())
    }
}

@Composable
fun VerseText(
    content: MushafPageContent,
    verse: VerseKey,
    style: QuranTextStyle,
    modifier: Modifier = Modifier,
    recitedWords: () -> WordRange? = { null },
    interaction: PageInteraction? = null,
) {
    val blocks = remember(content.page, verse) { listOf(content.page.verseBlock(verse)) }
    FlowBox(blocks, content.number, style, justified = false, modifier) { layout ->
        FlowGlyphs(layout, emptySet(), null, recitedWords, Modifier.pageGestures(layout, interaction))
        VerseSemantics(content, listOf(verse), layout, interaction?.verseActions.orEmpty())
    }
}

@Composable
fun PassageText(
    content: MushafPageContent,
    verses: List<VerseKey>,
    style: QuranTextStyle,
    modifier: Modifier = Modifier,
    quote: DhikrPart.Verses? = null,
    highlight: VerseKey? = null,
    recitedWords: () -> WordRange? = { null },
) {
    val blocks = remember(content.page, verses, quote) { listOf(content.page.passageBlock(verses, quote)) }
    val spoken = remember(content, quote) { content.quoting(quote) }
    FlowBox(blocks, content.number, style, justified = false, modifier, centered = true) { layout ->
        FlowGlyphs(layout, setOfNotNull(highlight), null, recitedWords)
        VerseSemantics(spoken, verses, layout, emptyList())
    }
}

@Composable
fun SurahHeading(
    surah: Int,
    page: Int,
    style: QuranTextStyle,
    modifier: Modifier = Modifier,
    basmalaHighlighted: Boolean = false,
) {
    val blocks = remember(surah) {
        listOfNotNull(
            FlowBlock.SurahName(surah),
            FlowBlock.Basmala(surah).takeIf {
                surah !in SurahsWithoutBasmalaLine
            },
        )
    }
    FlowBox(blocks, page, style, justified = false, modifier) { layout ->
        FlowGlyphs(layout, emptySet(), surah.takeIf { basmalaHighlighted }, { null })
    }
}

@Composable
private fun FlowBox(
    blocks: List<FlowBlock>,
    page: Int,
    style: QuranTextStyle,
    justified: Boolean,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    content: @Composable (PageLayout) -> Unit,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val fonts = rememberPageFonts(page)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth.toFloat()
        val layout = remember(blocks, width, style, fonts, density, centered) {
            val geometry = PageGeometry.flowing(width, with(density) { style.size.toPx() }, style.lineSpacing)
            layoutFlow(blocks, geometry, justified, fonts, measurer, density, centered)
        }
        Box(Modifier.fillMaxWidth().height(with(density) { layout.geometry.height.toDp() })) { content(layout) }
    }
}

@Composable
private fun FlowGlyphs(
    layout: PageLayout,
    highlights: Set<VerseKey>,
    basmala: Int?,
    recitedWords: () -> WordRange?,
    modifier: Modifier = Modifier,
) {
    val colors = TawakkulTheme.pageColors
    val wordColors = wordColors()
    Canvas(modifier.fillMaxWidth().height(with(LocalDensity.current) { layout.geometry.height.toDp() })) {
        drawHighlight(layout, highlights, basmala, colors.verseFocus)
        drawText(layout, colors.ink, recitedWords(), wordColors)
    }
}

private val SurahsWithoutBasmalaLine = setOf(1, 9)
