package com.tawakkul.feature.reader

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.TextSize
import com.tawakkul.core.model.VerseKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class ReadingViewsScreenshotTest(private val case: Case) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsTheView() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        RuntimeEnvironment.setQualifiers("+${case.language}")
        val state = realReaderState(case.page, case.settings, case.language)
        compose.setContent {
            InLanguage(case.language) {
                ReaderScreen(
                    state = state.copy(
                        anchor = case.verse ?: state.anchor,
                        highlight = case.highlight,
                    ),
                    actions = ReaderActions(),
                )
            }
        }
        if (case.sheet) {
            val label = if (case.language == "ar") "طريقة العرض وحجم الخط" else "Reading view and text size"
            compose.onNodeWithContentDescription(label).performClick()
        }
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/reader_view_${case.name}.png")
    }

    data class Case(
        val name: String,
        val language: String,
        val settings: ReadingSettings,
        val page: Int = 42,
        val verse: VerseKey? = null,
        val highlight: VerseKey? = null,
        val sheet: Boolean = false,
    ) {
        override fun toString() = name
    }

    companion object {
        private fun settings(view: ReadingView, size: Int = TextSize.DEFAULT, colour: PageColour = PageColour.Light) =
            ReadingSettings(view = view, textSize = size, pageColour = colour)

        private val sizes = listOf(ReadingView.Flowing, ReadingView.VerseByVerse).flatMap { view ->
            listOf(TextSize.MIN, TextSize.MAX).flatMap { size ->
                listOf(
                    Case("${view}_${size}_en", "en", settings(view, size)),
                    Case("${view}_${size}_ar", "ar", settings(view, size, PageColour.Night)),
                )
            }
        }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Case> = sizes + listOf(
            Case(
                "Flowing_default_sepia_en",
                "en",
                settings(ReadingView.Flowing, colour = PageColour.Sepia),
                highlight = VerseKey(2, 254),
            ),
            Case(
                "Flowing_compact_604_en",
                "en",
                settings(ReadingView.Flowing).copy(lineSpacing = LineSpacing.Compact),
                page = 604,
            ),
            Case(
                "VerseByVerse_default_sepia_en",
                "en",
                settings(ReadingView.VerseByVerse, colour = PageColour.Sepia),
                highlight = VerseKey(2, 253),
            ),
            Case("VerseByVerse_fatihah_ar", "ar", settings(ReadingView.VerseByVerse), page = 1),
            Case(
                "VerseByVerse_shared_tafsir_ar",
                "ar",
                settings(ReadingView.VerseByVerse),
                page = 313,
                verse = VerseKey(20, 25),
            ),
            Case("sheet_flowing_en", "en", settings(ReadingView.Flowing), sheet = true),
            Case(
                "sheet_verse_ar",
                "ar",
                settings(ReadingView.VerseByVerse, size = 44, colour = PageColour.Night),
                sheet = true,
            ),
            Case("sheet_mushaf_en", "en", ReadingSettings(), sheet = true),
        )
    }
}
