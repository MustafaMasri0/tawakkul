package com.tawakkul.feature.reader

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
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
class RecitedWordScreenshotTest(
    private val view: ReadingView,
    private val colour: PageColour,
    private val language: String,
) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun marksTheRecitedWord() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(42, ReadingSettings(view = view, pageColour = colour), language)
            .copy(anchor = VERSE)
            .reciting(VERSE, word = 6)
        compose.setContent {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
        compose.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/word_${view}_${colour}_$language.png")
    }

    companion object {
        private val VERSE = VerseKey(2, 255)

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1} {2}")
        fun cases(): List<Array<Any>> = ReadingView.entries.flatMap { view ->
            listOf(
                PageColour.Light to "en",
                PageColour.Sepia to "ar",
                PageColour.Night to "en",
            ).map { (colour, language) ->
                arrayOf<Any>(view, colour, language)
            }
        }
    }
}
