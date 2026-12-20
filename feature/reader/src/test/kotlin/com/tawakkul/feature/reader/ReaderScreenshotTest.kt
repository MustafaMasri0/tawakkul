package com.tawakkul.feature.reader

import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderScreenshotTest(private val page: Int, private val colour: PageColour, private val language: String) {
    @Test
    fun showsThePage() {
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(page, ReadingSettings(pageColour = colour))
        captureRoboImage("build/outputs/roborazzi/reader_p${page}_${colour.name.lowercase()}_$language.png") {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "page {0} {1} {2}")
        fun cases(): List<Array<Any>> = listOf(1, 2, 42, 604).flatMap { page ->
            listOf(PageColour.Light, PageColour.Sepia, PageColour.Night).flatMap { colour ->
                listOf("en", "ar").map { language -> arrayOf<Any>(page, colour, language) }
            }
        }
    }
}
