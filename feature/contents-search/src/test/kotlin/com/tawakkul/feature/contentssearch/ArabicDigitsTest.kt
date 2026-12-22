package com.tawakkul.feature.contentssearch

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.model.VerseRange
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures
import com.tawakkul.feature.contentssearch.contents.ContentsScreen
import com.tawakkul.feature.contentssearch.contents.ContentsTab
import com.tawakkul.feature.contentssearch.contents.ContentsUiState
import com.tawakkul.feature.contentssearch.contents.ReadingPlace
import com.tawakkul.feature.contentssearch.contents.SavedPlace
import com.tawakkul.feature.contentssearch.search.GoToRow
import com.tawakkul.feature.contentssearch.search.MissingVerse
import com.tawakkul.feature.contentssearch.search.SearchResults
import com.tawakkul.feature.contentssearch.search.SearchScreen
import com.tawakkul.feature.contentssearch.search.SearchUiState
import com.tawakkul.feature.contentssearch.search.VerseNote
import com.tawakkul.feature.contentssearch.search.VerseResults
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rAE-w411dp-h2400dp-xhdpi", sdk = [35])
class ArabicDigitsTest {
    @get:Rule
    val compose = createComposeRule()

    private val now = Instant.now()

    @Test
    fun surahsAndTheRecentPlace() = assertArabicDigits("الجزء ٢", "٣ دقائق", "٢٨٦ آية", "بقيت ٧ صفحات") {
        Contents(
            contents.copy(
                reading = contents.reading?.copy(surah = 3),
                recentPlaces = ContentsFixtures.recentPlaces(now).take(1),
            ),
        )
    }

    @Test
    fun juzAndTheirQuarters() = assertArabicDigits(
        "إخفاء أرباع الجزء ١",
        "إظهار أرباع الجزء ٢",
        "الحزب ٢",
        "ربع الحزب ١",
        "نصف الحزب ١",
        "ثلاثة أرباع الحزب ١",
        "من البقرة ١٤٢",
    ) {
        Contents(contents.copy(tab = ContentsTab.Juz, expandedJuz = setOf(1)))
    }

    @Test
    fun pagePicker() = assertArabicDigits("من ٦٠٤", "البقرة ٢٥٣–٢٥٦", "الجزء ٣", "اذهب إلى الصفحة ٤٢") {
        Contents(contents.copy(tab = ContentsTab.Page))
    }

    @Test
    fun savedPlaces() = assertArabicDigits("البقرة ٢٥٥", "الصفحة ٤٢ · الجزء ٣", "الصفحة ٢٢", "البقرة ١٤٢") {
        Contents(
            contents.copy(
                tab = ContentsTab.Saved,
                saved = listOf(
                    SavedPlace(VerseKey(2, 255), BookmarkKind.Verse, now.minus(5, ChronoUnit.DAYS), page = 42, juz = 3),
                    SavedPlace(VerseKey(2, 142), BookmarkKind.Page, now.minus(40, ChronoUnit.DAYS), page = 22, juz = 2),
                ),
            ),
        )
    }

    @Test
    fun goToRows() = assertArabicDigits("٢٠٠ آية", "البقرة ٢٥٥", "الصفحة ٤٢", "من البقرة ١٤٢", "صفحة\u00A0٢٢") {
        Search(
            SearchUiState(
                surahs = ContentsFixtures.surahs,
                goTo = listOf(
                    GoToRow.OpenSurah(ContentsFixtures.surahs[2]),
                    GoToRow.OpenVerse(ContentsFixtures.surahs[1], ayah = 255, page = 42),
                    GoToRow.OpenPage(ContentsFixtures.pageSummaries[1]),
                    GoToRow.OpenJuz(ContentsFixtures.juzs[1]),
                ),
            ),
        )
    }

    @Test
    fun aMissingVerse() = assertArabicDigits("فيها ٢٨٦ آية", "الآية ٣٠٠", "صفحة\u00A0٤٩", "الآية ٣٠٠ بالعدّ") {
        Search(
            SearchUiState(
                surahs = ContentsFixtures.surahs,
                missingVerse = MissingVerse(
                    surah = ContentsFixtures.surahs[1],
                    ayah = 300,
                    suggestions = listOf(
                        GoToRow.OpenVerse(ContentsFixtures.surahs[1], 286, page = 49, VerseNote.LastOfSurah),
                        GoToRow.OpenVerse(ContentsFixtures.surahs[2], 7, page = 50, VerseNote.CountedFromStart),
                    ),
                ),
            ),
        )
    }

    @Test
    fun searchResults() = assertArabicDigits("١٢ آية", "البقرة ٢٥٥، صفحة ٤٢", "البقرة ٢٥٥–٢٥٦، صفحة ٤٢", "الصفحة ٤٢") {
        val verse = ContentsFixtures.verses.first { it.key == VerseKey(2, 255) }
        val words = listOf(MatchWord(glyph = "\uFB51", matched = true))
        val translation = MatchedTranslation(VerseRange(2, 255, 256), "تفسير", matches = emptyList())
        Search(
            SearchUiState(
                surahs = ContentsFixtures.surahs,
                results = SearchResults(
                    arabic = VerseResults(count = 1, matches = listOf(VerseMatch(verse, words))),
                    translation = VerseResults(count = 12, matches = listOf(VerseMatch(verse, words, translation))),
                ),
            ),
        )
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun englishKeepsItsDigits() {
        compose.setContent { TawakkulTheme { Contents(contents.copy(tab = ContentsTab.Page)) } }

        val texts = shownAndSpokenTexts()
        listOf("42", "of 604", "Al-Baqarah 253–256", "Juz 3", "Go to page 42").forEach { assertTrue(it, it in texts) }
    }

    private fun assertArabicDigits(vararg expected: String, content: @Composable () -> Unit) {
        compose.setContent { TawakkulTheme { content() } }

        val texts = shownAndSpokenTexts()
        assertEquals(emptyList<String>(), texts.filter { text -> text.any { it in '0'..'9' } })
        expected.forEach { part -> assertTrue("$part in $texts", texts.any { part in it }) }
    }

    private fun shownAndSpokenTexts(): List<String> =
        compose.onRoot(useUnmergedTree = true).fetchSemanticsNode().withDescendants().flatMap { it.texts() }

    private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
        listOf(this) + children.flatMap { it.withDescendants() }

    private fun SemanticsNode.texts(): List<String> = listOfNotNull(
        config.getOrNull(SemanticsProperties.StateDescription),
        config.getOrNull(SemanticsActions.OnClick)?.label,
    ) + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
        config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
        config.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label }

    @Composable
    private fun Contents(state: ContentsUiState) = ContentsScreen(
        uiState = state,
        onBack = {},
        onSelectTab = {},
        onToggleJuz = {},
        onPickPage = {},
        onJump = {},
    )

    @Composable
    private fun Search(state: SearchUiState) = SearchScreen(
        uiState = state.copy(query = "آية", searchedFor = "آية"),
        onQueryChange = {},
        onScopeChange = {},
        onLoadMore = {},
        onSearch = {},
        onBack = {},
        onJump = {},
        onOpenPlace = {},
        onRemoveRecent = {},
        onClearRecents = {},
    )

    private val contents = ContentsUiState(
        surahs = ContentsFixtures.surahs,
        juzs = ContentsFixtures.juzs,
        reading = ReadingPlace(surah = 2, page = 42, juz = 3, pagesLeft = 7, progress = 41f / 48),
        pageCount = 604,
        pickedPage = 42,
        pickedPageSummary = ContentsFixtures.pageSummaries[1],
    )
}
