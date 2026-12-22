package com.tawakkul.feature.reader

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.VerseKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class VerseActionsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sheetEnglishLight() = capture("sheet_light_en", "en", PageColour.Light, realSelection(VerseKey(2, 255)))

    @Test
    fun sheetBookmarkedArabicNight() = capture(
        name = "sheet_bookmarked_night_ar",
        language = "ar",
        colour = PageColour.Night,
        selection = realSelection(VerseKey(2, 255)),
        bookmarked = true,
    )

    @Test
    fun selectingSeveralVersesSepia() = capture(
        name = "selecting_sepia_en",
        language = "en",
        colour = PageColour.Sepia,
        selection = realSelection(VerseKey(2, 255), VerseKey(2, 256), VerseKey(2, 257), extending = true),
    )

    @Test
    fun savedPageArabicLight() = capture("page_bookmarked_light_ar", "ar", PageColour.Light, null, bookmarked = true)

    private fun capture(
        name: String,
        language: String,
        colour: PageColour,
        selection: VerseSelection?,
        bookmarked: Boolean = false,
    ) {
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(42, ReadingSettings(pageColour = colour)).copy(
            selection = selection,
            bookmarkedPages = if (bookmarked && selection == null) setOf(VerseKey(2, 253)) else emptySet(),
            bookmarkedVerses = if (bookmarked) setOf(VerseKey(2, 255)) else emptySet(),
        )
        compose.setContent { InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) } }
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/reader_$name.png")
    }
}
