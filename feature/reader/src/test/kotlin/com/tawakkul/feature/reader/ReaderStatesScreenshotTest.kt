package com.tawakkul.feature.reader

import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PrayerRoute
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderStatesScreenshotTest {
    @Test
    fun jumpInWithLivePillEnglish() = jumpIn("en", PageColour.Light)

    @Test
    fun jumpInWithLivePillArabicSepia() = jumpIn("ar", PageColour.Sepia)

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun landscapeColumn() {
        val state = realReaderState(42)
        captureRoboImage("build/outputs/roborazzi/reader_landscape_en.png") {
            ReaderScreen(state = state, actions = ReaderActions())
        }
    }

    private fun jumpIn(language: String, colour: PageColour) {
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(42, ReadingSettings(pageColour = colour)).copy(
            highlight = VerseKey(2, 255),
            backTo = verseOn(7, VerseKey(2, 38)),
            liveState = LiveState(if (language == "ar") "المغرب ١٧:٣٥" else "Maghrib · 17:35", PrayerRoute),
        )
        captureRoboImage("build/outputs/roborazzi/reader_jump_live_${colour.name.lowercase()}_$language.png") {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
    }
}
