package com.tawakkul.feature.reader

import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.LiveState
import java.time.LocalTime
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

    @Test
    fun recitingEnglish() = reciting("en", ReadingSettings(pageColour = PageColour.Light), VerseKey(2, 255))

    @Test
    fun recitingArabicSepia() = reciting("ar", ReadingSettings(pageColour = PageColour.Sepia), VerseKey(2, 255))

    @Test
    fun recitingVerseByVerseNight() = reciting(
        "en",
        ReadingSettings(view = ReadingView.VerseByVerse, pageColour = PageColour.Night),
        VerseKey(2, 253),
    )

    @Test
    fun leftTheRecitationArabic() = reciting(
        "ar",
        ReadingSettings(pageColour = PageColour.Light),
        VerseKey(2, 254),
        following = false,
        backTo = verseOn(7, VerseKey(2, 38)),
    )

    @Test
    fun waitingForInternet() = reciting(
        "en",
        ReadingSettings(pageColour = PageColour.Night),
        VerseKey(2, 254),
        status = PlaybackStatus.Waiting,
    )

    @Test
    fun recitingTheBasmala() = reciting(
        "en",
        ReadingSettings(pageColour = PageColour.Light),
        VerseKey(36, 1),
        page = 440,
        basmala = true,
    )

    private fun reciting(
        language: String,
        settings: ReadingSettings,
        verse: VerseKey,
        page: Int = 42,
        status: PlaybackStatus = PlaybackStatus.Playing,
        following: Boolean = true,
        basmala: Boolean = false,
        backTo: Verse? = null,
    ) {
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(page, settings, language).reciting(verse, status, following, basmala)
            .copy(backTo = backTo)
        val name = listOf("reader_reciting", settings.view, settings.pageColour, status, language)
        captureRoboImage("build/outputs/roborazzi/${name.joinToString("_").lowercase()}_$following$basmala.png") {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
    }

    @Test
    fun adhkarInThePill() = pill("en", PageColour.Light, LiveState.Adhkar(AdhkarSet.AfterPrayer))

    @Test
    fun unfinishedAdhkarInThePillArabic() =
        pill("ar", PageColour.Night, LiveState.Adhkar(AdhkarSet.Evening, said = 14, size = 22))

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun unfinishedAdhkarInThePillAtTheLargestText() {
        RuntimeEnvironment.setFontScale(2f)
        pill("en", PageColour.Sepia, LiveState.Adhkar(AdhkarSet.Sleep, said = 14, size = 22))
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun longCountsInThePill() {
        pill("en", PageColour.Light, LiveState.Adhkar(AdhkarSet.AfterPrayer, said = 5, size = 13))
        pill("ar", PageColour.Light, LiveState.Adhkar(AdhkarSet.AfterPrayer, said = 5, size = 13))
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun aLongCountInThePillOnASmallPhone() =
        pill("en", PageColour.Night, LiveState.Adhkar(AdhkarSet.AfterPrayer, said = 12, size = 13))

    private fun pill(language: String, colour: PageColour, live: LiveState.Adhkar) {
        val name = "${live.set}_${live.said}".lowercase()
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(42, ReadingSettings(pageColour = colour)).copy(liveState = live)
        captureRoboImage("build/outputs/roborazzi/reader_pill_${name}_${colour.name.lowercase()}_$language.png") {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
    }

    private fun jumpIn(language: String, colour: PageColour) {
        RuntimeEnvironment.setQualifiers("+$language")
        val state = realReaderState(42, ReadingSettings(pageColour = colour)).copy(
            highlight = VerseKey(2, 255),
            backTo = verseOn(7, VerseKey(2, 38)),
            liveState = LiveState.NextPrayer(Prayer.Maghrib, isJumuah = false, LocalTime.of(17, 35), countdown = null),
        )
        captureRoboImage("build/outputs/roborazzi/reader_jump_live_${colour.name.lowercase()}_$language.png") {
            InLanguage(language) { ReaderScreen(state = state, actions = ReaderActions()) }
        }
    }
}
