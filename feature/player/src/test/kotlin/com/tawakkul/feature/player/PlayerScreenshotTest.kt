package com.tawakkul.feature.player

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.audio.ListeningOptions
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.Repetition
import com.tawakkul.core.audio.Sleep
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.OfflineOffer
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.audio.download.SurahRecitation
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.PanelBar
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VersePause
import com.tawakkul.core.quran.mushafPage
import com.tawakkul.core.testing.FakeRecitationPlayer
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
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
class PlayerScreenshotTest {
    @Test
    fun playingEnglish() = capture("playing", "en", ReadingMode.Light, state(VerseKey(2, 255), page = 42))

    @Test
    fun playingArabicNight() = capture("playing", "ar", ReadingMode.Night, state(VerseKey(2, 255), page = 42))

    @Test
    fun waitingEnglishNight() = capture(
        "waiting",
        "en",
        ReadingMode.Night,
        state(VerseKey(2, 256), page = 42, status = PlaybackStatus.Waiting),
    )

    @Test
    fun basmalaArabic() = capture("basmala", "ar", ReadingMode.Light, state(VerseKey(36, 1), 440, basmala = true))

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun landscapeEnglish() = capture("landscape", "en", ReadingMode.Light, state(VerseKey(2, 255), page = 42))

    @Test
    @Config(qualifiers = "w360dp-h720dp-xxhdpi")
    fun panelEnglish() = capturePanel("en", ReadingMode.Light)

    @Test
    @Config(qualifiers = "w360dp-h720dp-xxhdpi")
    fun panelArabicNight() = capturePanel("ar", ReadingMode.Night)

    @Test
    fun repeatingEnglish() = capture("repeating", "en", ReadingMode.Light, repeating())

    @Test
    fun repeatingArabicNight() = capture("repeating", "ar", ReadingMode.Night, repeating())

    @Test
    @Config(qualifiers = "w390dp-h1040dp-xxhdpi")
    fun optionsEnglish() = captureOptions("en", ReadingMode.Light)

    @Test
    @Config(qualifiers = "w390dp-h1040dp-xxhdpi")
    fun optionsEnglishNight() = captureOptions("en", ReadingMode.Night)

    @Test
    @Config(qualifiers = "w390dp-h1040dp-xxhdpi")
    fun optionsArabic() = captureOptions("ar", ReadingMode.Light)

    @Test
    @Config(qualifiers = "w390dp-h1040dp-xxhdpi")
    fun optionsArabicNight() = captureOptions("ar", ReadingMode.Night)

    @Test
    fun mobileDataEnglish() = captureDialog("en")

    @Test
    fun mobileDataArabic() = captureDialog("ar")

    @Test
    fun downloadWaitingArabic() = capture(
        "download_waiting",
        "ar",
        ReadingMode.Light,
        state(VerseKey(2, 255), page = 42)
            .copy(download = SurahDownload(0L, 1L, DownloadStatus.WaitingForWifi)),
    )

    @Test
    fun offlineOfferEnglish() = captureOffer("en")

    @Test
    fun offlineOfferArabic() = captureOffer("ar")

    private fun capturePanel(language: String, mode: ReadingMode) = capture("panel", language, mode) {
        CompositionLocalProvider(LocalPanelBar provides PanelBar(showsBack = false, onClose = {})) {
            PlayerScreen(repeating(), PlayerActions(), ListeningActions())
        }
    }

    private fun captureOffer(language: String) = capture("offline_offer", language, ReadingMode.Light) {
        val offer = OfflineOffer.Listen(Recitation.Minshawi, SurahRecitation(Recitation.Alafasy, 2))
        OfflineSnackbar(offer, onAccept = {})
    }

    private fun captureOptions(language: String, mode: ReadingMode) = capture("options", language, mode) {
        ListeningSheet(repeating(), ListeningSection.Repeat, ListeningActions(), onDismiss = {})
    }

    private fun repeating(): PlayerUiState.Ready {
        val ready = state(VerseKey(2, 255), page = 42)
        return ready.copy(
            playback = ready.playback.copy(verseRepeat = Repetition(2, 3), rangeRepeat = Repetition(1, 5)),
            options = ListeningOptions(verseTimes = 3, rangeTimes = 5, pause = VersePause.FiveSeconds, speed = 0.75f),
            sleep = Sleep(SleepChoice.ThirtyMinutes, minutesLeft = 24),
        )
    }

    private fun captureDialog(language: String) = capture("mobile_data", language, ReadingMode.Light) {
        MobileDataDialog(onListen = {}, onWaitForWifi = {})
    }

    private fun capture(name: String, language: String, mode: ReadingMode, state: PlayerUiState) =
        capture(name, language, mode) { PlayerScreen(state, PlayerActions(), ListeningActions()) }

    private fun capture(name: String, language: String, mode: ReadingMode, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        captureRoboImage("build/outputs/roborazzi/player_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode, content = content)
            }
        }
    }

    private fun state(
        verse: VerseKey,
        page: Int,
        status: PlaybackStatus = PlaybackStatus.Playing,
        basmala: Boolean = false,
    ): PlayerUiState.Ready {
        val database =
            quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
        val quran = OfflineQuranRepository(database.quranDao())
        return runBlocking {
            PlayerUiState.Ready(
                playback = FakeRecitationPlayer.playbackOf(verse, verse.ayah + 5, basmala).copy(status = status),
                surah = quran.surahs().first { it.number == verse.surah },
                content = quran.mushafPage(page),
                downloadSize = 52_400_000L,
                progress = flowOf(RecitationProgress(elapsed = 185_000L, duration = 945_000L)),
            )
        }.also { database.close() }
    }
}
