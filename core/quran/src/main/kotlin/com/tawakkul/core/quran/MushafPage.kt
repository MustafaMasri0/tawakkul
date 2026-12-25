package com.tawakkul.core.quran

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tawakkul.core.designsystem.component.formatArabicNumber
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.PageColors
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import kotlin.math.roundToInt

@Composable
fun MushafPage(
    content: MushafPageContent,
    top: Dp,
    bottom: Dp,
    modifier: Modifier = Modifier,
    fit: PageFit = PageFit.FillHeight,
    highlights: Set<VerseKey> = emptySet(),
    highlightedBasmala: Int? = null,
    recitedWords: () -> WordRange? = { null },
    interaction: PageInteraction? = null,
    inset: PageInset? = null,
    covered: Dp = 0.dp,
) {
    val colors = TawakkulTheme.pageColors
    val wordColors = wordColors()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val fonts = rememberPageFonts(content.number)
    BoxWithConstraints(if (inset == null) modifier.background(colors.paper) else modifier) {
        val width = constraints.maxWidth.toFloat()
        val topPx = with(density) { top.toPx() }
        val bottomPx = with(density) { bottom.toPx() }
        val geometry = when (fit) {
            PageFit.FillHeight -> PageGeometry.filling(width, constraints.maxHeight.toFloat(), topPx, bottomPx)
            PageFit.FitWidth -> PageGeometry.scrolling(width, topPx, bottomPx)
        }
        val layout = remember(content.page, geometry, fonts, density) {
            layoutPage(content.page, geometry, fonts, measurer, density)
        }
        val pageModifier = if (fit == PageFit.FitWidth) {
            Modifier.fillMaxWidth().height(with(density) { geometry.height.toDp() })
        } else {
            Modifier.fillMaxSize()
        }
        val scale = { inset?.scaleOf(geometry, density) ?: PageScale.None }
        val focused = highlights + listOfNotNull(highlightedBasmala?.let { VerseKey(it, 1) })
        val lift by animateFloatAsState(
            targetValue = if (inset == null || covered == 0.dp) {
                0f
            } else {
                layout.liftFor(focused, scale(), with(density) { covered.toPx() })
            },
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        )
        Canvas(pageModifier.resizedWidth(inset, scale)) { drawPageEdges(content.number, colors) }
        Box(
            contentAlignment = AbsoluteAlignment.TopLeft,
            modifier = pageModifier.resized(inset, scale) { lift }.pageGestures(layout, interaction),
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawHighlight(layout, highlights, highlightedBasmala, colors.verseFocus)
                drawText(layout, colors.ink, recitedWords(), wordColors)
            }
            PageDecorations(content, layout, colors)
            VerseSemantics(content, content.page.verses, layout, interaction?.verseActions.orEmpty())
        }
    }
}

@Composable
internal fun rememberPageFonts(page: Int): PageFonts {
    val assets = LocalContext.current.assets
    return remember(page) {
        PageFonts(
            page = MadaniV1Fonts.pageFontFamily(page, assets),
            textScale = MadaniV1Fonts.textScale(page),
            surahNames = MadaniV1Fonts.surahNamesFontFamily(assets),
            basmala = MadaniV1Fonts.basmalaFontFamily(assets),
        )
    }
}

@Composable
private fun PageDecorations(content: MushafPageContent, layout: PageLayout, colors: PageColors) {
    val density = LocalDensity.current
    val geometry = layout.geometry
    val labelStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = density.fixedSp(geometry.width * LABEL_PER_WIDTH),
        lineHeight = density.fixedSp(geometry.width * LABEL_PER_WIDTH * LABEL_LINE),
        fontWeight = FontWeight.Medium,
        color = colors.frame,
    )
    val labelHeight = geometry.width * LABEL_PER_WIDTH * LABEL_LINE
    PageHeader(content, geometry, labelStyle, labelHeight)
    Text(
        text = formatArabicNumber(content.number),
        style = labelStyle,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .absoluteOffset {
                val band = geometry.height - geometry.linesBottom
                IntOffset(0, (geometry.linesBottom + band - labelHeight - band / BOTTOM_LABEL_DIVISOR).roundToInt())
            }
            .clearAndSetSemantics {},
    )
    MarginMarkers(content, layout, labelStyle)
}

@Composable
private fun PageHeader(content: MushafPageContent, geometry: PageGeometry, style: TextStyle, labelHeight: Float) {
    val margin = with(LocalDensity.current) { geometry.margin.toDp() }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .absoluteOffset {
                    IntOffset(0, (geometry.linesTop - labelHeight - geometry.lineHeight * HEADER_GAP).roundToInt())
                }
                .padding(horizontal = margin)
                .clearAndSetSemantics {},
        ) {
            Text(text = content.surahName, style = style, modifier = Modifier.weight(1f))
            Text(
                text = stringResource(
                    R.string.quran_page_juz_hizb,
                    formatArabicNumber(content.juz),
                    formatArabicNumber(content.hizb),
                ),
                style = style,
            )
        }
    }
}

@Composable
private fun MarginMarkers(content: MushafPageContent, layout: PageLayout, style: TextStyle) {
    val density = LocalDensity.current
    val geometry = layout.geometry
    val outerLeft = content.number % 2 == 0
    val markerStyle = style.copy(
        fontSize = density.fixedSp(geometry.width * MARKER_PER_WIDTH),
        lineHeight = density.fixedSp(geometry.width * MARKER_PER_WIDTH * LABEL_LINE),
    )
    content.quarterStarts.forEach { (verse, quarter) ->
        val row = layout.firstRowOf(verse) ?: return@forEach
        val centreY = geometry.lineTop(row) + geometry.lineHeight / 2
        val inset = geometry.margin * MARKER_CENTRE
        val centreX = if (outerLeft) inset else geometry.width - inset
        Text(
            text = markerLabel(quarter),
            style = markerStyle,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .absoluteOffset { IntOffset(centreX.roundToInt(), centreY.roundToInt()) }
                .centredOnOrigin()
                .rotate(if (outerLeft) -QUARTER_TURN else QUARTER_TURN)
                .clearAndSetSemantics {},
        )
    }
}

@Composable
internal fun Modifier.pageGestures(layout: PageLayout, interaction: PageInteraction?): Modifier {
    if (interaction == null) return this
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(interaction)
    val currentLayout by rememberUpdatedState(layout)
    return pointerInput(Unit) {
        detectTapGestures(
            onTap = { point ->
                val hit = currentLayout.hit(point)
                val word = hit?.word
                val tapWord = current.onTapWord
                when {
                    hit != null && (hit.onMarker || current.selecting) -> current.onSelectVerse(hit.verse)
                    word != null && tapWord != null -> tapWord(hit.verse, word)
                    else -> current.onTap()
                }
            },
            onLongPress = { point ->
                currentLayout.hit(point)?.let { hit ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    current.onSelectVerse(hit.verse)
                }
            },
        )
    }
}

@Composable
internal fun VerseSemantics(
    content: MushafPageContent,
    verses: List<VerseKey>,
    layout: PageLayout,
    actions: List<VerseAccessibilityAction>,
) {
    val density = LocalDensity.current
    Box(
        modifier = Modifier.fillMaxSize().semantics { isTraversalGroup = true },
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        verses.forEachIndexed { index, verse ->
            val bounds = layout.verseBounds(verse) ?: return@forEachIndexed
            val onOneRow = layout.verseRows(verse).size == 1
            val description = verseDescription(content.verseTexts[verse].orEmpty(), verse.ayah)
            Box(
                Modifier
                    .zIndex(if (onOneRow) 1f else 0f)
                    .absoluteOffset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                    .width(with(density) { bounds.width.toDp() })
                    .height(with(density) { bounds.height.toDp() })
                    .semantics {
                        contentDescription = description
                        traversalIndex = index.toFloat()
                        if (actions.isNotEmpty()) {
                            customActions = actions.map { action ->
                                CustomAccessibilityAction(action.label(verse)) {
                                    action.onAction(verse)
                                    true
                                }
                            }
                        }
                    },
            )
        }
    }
}

@Composable
private fun verseDescription(text: String, ayah: Int): String =
    stringResource(R.string.quran_verse_description, text, localizedNumber(ayah))

private fun Modifier.centredOnOrigin() = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.place(-placeable.width / 2, -placeable.height / 2) }
}

@Composable
private fun markerLabel(quarter: HizbQuarter): String {
    val hizb = formatArabicNumber(quarter.hizb)
    return when {
        quarter.startsJuz -> stringResource(R.string.quran_marker_juz, formatArabicNumber(quarter.juz))
        quarter.quarter == 0 -> stringResource(R.string.quran_marker_hizb, hizb)
        quarter.quarter == 1 -> stringResource(R.string.quran_marker_quarter, hizb)
        quarter.quarter == 2 -> stringResource(R.string.quran_marker_half, hizb)
        else -> stringResource(R.string.quran_marker_three_quarters, hizb)
    }
}

private const val LABEL_PER_WIDTH = 0.0333f
private const val MARKER_PER_WIDTH = 0.024f
private const val LABEL_LINE = 1.5f
private const val MARKER_CENTRE = 0.62f
private const val QUARTER_TURN = 90f
private const val BOTTOM_LABEL_DIVISOR = 3
private const val HEADER_GAP = 0.25f
