package com.tawakkul.feature.contentssearch.contents

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.VerseKey
import java.time.Instant
import java.time.temporal.ChronoUnit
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
class ContentsScreenshotTest(private val locale: String, private val mode: ReadingMode) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun surahsWithOneRecentPlace() =
        capture("surahs", base.copy(recentPlaces = ContentsFixtures.recentPlaces(Instant.now()).take(1)))

    @Test
    fun surahsAfterReadingOn() =
        capture("surahs-read-on", base.copy(recentPlaces = ContentsFixtures.recentPlaces(Instant.now()).drop(1)))

    @Test
    fun surahsWithRecentPlaces() =
        capture("surahs-recents", base.copy(recentPlaces = ContentsFixtures.recentPlaces(Instant.now())))

    @Test
    fun juzWithQuartersExpanded() = capture("juz", base.copy(tab = ContentsTab.Juz, expandedJuz = setOf(1)))

    @Test
    fun page() = capture("page", base.copy(tab = ContentsTab.Page))

    @Test
    fun savedEmpty() = capture("saved-empty", base.copy(tab = ContentsTab.Saved))

    @Test
    fun saved() {
        val now = Instant.now()
        capture(
            "saved",
            base.copy(
                tab = ContentsTab.Saved,
                saved = listOf(
                    SavedPlace(VerseKey(2, 255), BookmarkKind.Verse, now, page = 42, juz = 3),
                    SavedPlace(VerseKey(2, 142), BookmarkKind.Page, now.minus(1, ChronoUnit.DAYS), page = 22, juz = 2),
                    SavedPlace(VerseKey(1, 1), BookmarkKind.Verse, now.minus(9, ChronoUnit.DAYS), page = 1, juz = 1),
                ),
            ),
        )
    }

    private fun capture(name: String, state: ContentsUiState) {
        val night = if (mode == ReadingMode.Dark) "night" else "notnight"
        RuntimeEnvironment.setQualifiers("+$locale-$night")
        compose.setContent {
            val layoutDirection = if (locale == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                TawakkulTheme(readingMode = mode) {
                    ContentsScreen(
                        uiState = state,
                        onBack = {},
                        onSelectTab = {},
                        onToggleJuz = {},
                        onPickPage = {},
                        onJump = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/contents-$name-$locale-${mode.name.lowercase()}.png")
    }

    private val base = ContentsUiState(
        surahs = ContentsFixtures.surahs,
        juzs = ContentsFixtures.juzs,
        reading = ReadingPlace(surah = 2, page = 42, juz = 3, pagesLeft = 7, progress = 41f / 48),
        pageCount = 604,
        pickedPage = 42,
        pickedPageSummary = ContentsFixtures.pageSummaries[1],
    )

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
        fun parameters() = listOf("en", "ar").flatMap { locale ->
            listOf(ReadingMode.Light, ReadingMode.Dark).map { arrayOf<Any>(locale, it) }
        }
    }
}
