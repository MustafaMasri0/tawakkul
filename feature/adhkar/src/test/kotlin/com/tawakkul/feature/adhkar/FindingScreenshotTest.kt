package com.tawakkul.feature.adhkar

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.OwnDhikr
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class FindingScreenshotTest(private val language: String, private val mode: ReadingMode) {
    private val tasbih = OwnDhikr(1, "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 100, 33)
    private val free = OwnDhikr(2, "Alhamdulillah for everything", null, 1240)

    @Test
    fun occasions() = capture("occasions") { Occasions("") }

    @Test
    fun matches() = capture("matches") { Occasions(if (language == "ar") "استغفر" else "forgiveness") }

    @Test
    fun noMatches() = capture("no_matches") { Occasions("zzz") }

    @Test
    fun chapter() = capture("chapter") { Chapter(listOf(AdhkarFixtures.waking, AdhkarFixtures.sneezing), 0) }

    @Test
    fun chapterWithoutACounter() = capture("chapter_plain") { Chapter(listOf(AdhkarFixtures.reading), 2) }

    @Test
    fun chapterAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        capture("chapter_largest") { Chapter(listOf(AdhkarFixtures.waking), 2, canCount = true) }
    }

    @Test
    fun favorites() = capture("favorites") { Favorites(listOf(AdhkarFixtures.waking, AdhkarFixtures.reading)) }

    @Test
    fun noFavorites() = capture("favorites_empty") { Favorites(emptyList()) }

    @Test
    fun ownList() = capture("own_list") {
        OwnDhikrListScreen(listOf(tasbih, free, free.copy(id = 3, times = 0), tasbih.copy(id = 4, times = 0)), {
        }, {}, {})
    }

    @Test
    fun noOwnDhikr() = capture("own_empty") { OwnDhikrListScreen(emptyList(), {}, {}, {}) }

    @Test
    fun ownCounter() = capture("own_counter") { OwnDhikrScreen(OwnDhikrUiState(tasbih), OwnDhikrActions()) }

    @Test
    fun ownFreeCounter() = capture("own_free") { OwnDhikrScreen(OwnDhikrUiState(free), OwnDhikrActions()) }

    @Test
    fun ownFinished() = capture("own_finished") {
        OwnDhikrScreen(OwnDhikrUiState(tasbih.copy(times = 100)), OwnDhikrActions())
    }

    @Test
    fun ownCounterAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        capture("own_largest") { OwnDhikrScreen(OwnDhikrUiState(free, textSize = 36), OwnDhikrActions()) }
    }

    @Test
    fun form() = capture("own_form") { OwnDhikrFormScreen(OwnDhikrFormUiState.Ready(tasbih), { _, _ -> }, {}) }

    @Composable
    private fun Occasions(query: String) {
        val matches: AdhkarMatches? = if (query.isEmpty()) null else runBlocking { AdhkarFixtures.book.search(query) }
        OccasionsScreen(
            state = OccasionsUiState(AdhkarFixtures.chapters, matches = matches),
            onQueryChange = {},
            onOpen = {},
            onBack = {},
            opensSearch = query.isNotEmpty(),
            query = TextFieldState(query),
        )
    }

    @Composable
    private fun Chapter(dhikr: List<Dhikr>, chapter: Int, canCount: Boolean = dhikr.first().count != null) =
        ChapterScreen(
            state = ChapterUiState.Ready(
                title = AdhkarFixtures.chapters[chapter].title,
                dhikr = dhikr.map { DhikrUi(it, isFavorite = true) },
                settings = AdhkarSettings(),
                canCount = canCount,
            ),
            actions = AdhkarSetActions(),
        )

    @Composable
    private fun Favorites(dhikr: List<Dhikr>) = FavoritesScreen(
        state = FavoritesUiState.Ready(
            favorites = dhikr.map { kept ->
                Favorite(kept, AdhkarFixtures.chapters.first { it.number == kept.chapter }.title)
            },
            surahs = emptyList(),
        ),
        onOpen = {},
        onBack = {},
    )

    private fun capture(name: String, content: @Composable () -> Unit) = captureLook(name, language, mode, content)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
