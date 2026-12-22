package com.tawakkul.feature.contentssearch.search

import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.OfflineQuranRepository
import com.tawakkul.core.quran.OfflineQuranSearchRepository
import com.tawakkul.core.quran.OfflineTranslationSearchRepository
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [35])
class SearchScreenshotTest(private val locale: String, private val mode: ReadingMode) {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var translations: OfflineTranslationSearchRepository

    @Test
    fun goToAndResults() = capture("results", "رحمة") { surahs, quran, search ->
        SearchUiState(
            query = "رحمة",
            surahs = surahs,
            results = SearchResults(
                VerseResults(search.countMatches("رحمة"), search.matches("رحمة", offset = 0, limit = 6)),
            ),
        ).let { state ->
            state.copy(goTo = listOf(GoToRow.OpenVerse(surahs[1], 255, quran.verse(VerseKey(2, 255))!!.page)))
        }
    }

    @Test
    fun bareNumber() = capture("number", "3") { surahs, quran, _ ->
        SearchUiState(
            query = "3",
            surahs = surahs,
            goTo = listOf(
                GoToRow.OpenSurah(surahs[2]),
                GoToRow.OpenPage(quran.pageSummary(3)),
                GoToRow.OpenJuz(quran.juzs()[2]),
            ),
        )
    }

    @Test
    fun missingVerse() = capture("missing", "2:300") { surahs, quran, search ->
        val counted = search.verseAt(300)!!
        SearchUiState(
            query = "2:300",
            surahs = surahs,
            missingVerse = MissingVerse(
                surah = surahs[1],
                ayah = 300,
                suggestions = listOf(
                    GoToRow.OpenVerse(surahs[1], 286, quran.verse(VerseKey(2, 286))!!.page, VerseNote.LastOfSurah),
                    GoToRow.OpenPage(quran.pageSummary(300)),
                    GoToRow.OpenVerse(surahs[2], counted.key.ayah, counted.page, VerseNote.CountedFromStart),
                ),
            ),
        )
    }

    @Test
    fun noMatches() = capture("no-matches", "زخرفت") { surahs, _, _ ->
        SearchUiState(query = "زخرفت", surahs = surahs, results = SearchResults())
    }

    @Test
    fun translationOffer() = capture("translation-offer", query("mercy", "مكة")) { surahs, _, _ ->
        SearchUiState(
            query = query("mercy", "مكة"),
            scope = SearchScope.Arabic,
            surahs = surahs,
            results = SearchResults(offersTranslation = true),
            translationName = translationName(),
        )
    }

    @Test
    fun translationResults() = capture("translation", query("mercy lord", "معينا أهلي")) { surahs, _, _ ->
        translationState(query("mercy lord", "معينا أهلي"), surahs).copy(scope = SearchScope.Translation)
    }

    @Test
    fun arabicAndTranslationResults() = capture("all", query("believers", "الزكاة الأرض")) { surahs, _, search ->
        val query = query("believers", "الزكاة الأرض")
        val state = translationState(query, surahs)
        val arabic = VerseResults(search.countMatches(query), search.matches(query, offset = 0, limit = 6))
        state.copy(results = state.results?.copy(arabic = arabic))
    }

    private fun query(english: String, arabic: String) = if (locale == "ar") arabic else english

    private suspend fun translationName() = translations.translationName(locale)

    private suspend fun translationState(query: String, surahs: List<Surah>) = SearchUiState(
        query = query,
        surahs = surahs,
        results = SearchResults(
            translation = VerseResults(
                count = translations.countMatches(query, locale),
                matches = translations.matches(query, locale, offset = 0, limit = 6),
            ),
        ),
        translationName = translationName(),
    )

    @Test
    fun recents() = capture("recents", "") { surahs, _, _ ->
        SearchUiState(
            surahs = surahs,
            recentSearches = listOf("رحمة", "2:255", "kahf", "page 42"),
            recentPlaces = ContentsFixtures.recentPlaces(Instant.now()),
        )
    }

    private fun capture(
        name: String,
        query: String,
        state: suspend (
            surahs: List<Surah>,
            OfflineQuranRepository,
            OfflineQuranSearchRepository,
        ) -> SearchUiState,
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = quranDatabaseBuilder(context).allowMainThreadQueries().build()
        val installed = InstalledTranslations(context, Dispatchers.IO)
        translations = OfflineTranslationSearchRepository(database.quranSearchDao(), installed)
        val quran = OfflineQuranRepository(database.quranDao())
        val search = OfflineQuranSearchRepository(database.quranSearchDao())
        val uiState = runBlocking { state(quran.surahs(), quran, search) }
        installed.close()
        database.close()
        val night = if (mode == ReadingMode.Dark) "night" else "notnight"
        RuntimeEnvironment.setQualifiers("+$locale-$night")
        compose.setContent {
            val layoutDirection = if (locale == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                TawakkulTheme(readingMode = mode) {
                    SearchScreen(
                        uiState = uiState,
                        onQueryChange = {},
                        onScopeChange = {},
                        onLoadMore = {},
                        onSearch = {},
                        onBack = {},
                        onJump = {},
                        onOpenPlace = {},
                        onRemoveRecent = {},
                        onClearRecents = {},
                        fieldState = TextFieldState(query),
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/search-$name-$locale-${mode.name.lowercase()}.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun parameters() = listOf("en", "ar").flatMap { locale ->
            listOf(ReadingMode.Light, ReadingMode.Dark).map { arrayOf<Any>(locale, it) }
        }
    }
}
