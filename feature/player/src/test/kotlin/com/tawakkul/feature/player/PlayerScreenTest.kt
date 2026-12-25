package com.tawakkul.feature.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.espresso.Espresso
import com.tawakkul.core.audio.ListeningOptions
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.Repeats
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.OfflineOffer
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.designsystem.component.LocalPanelBar
import com.tawakkul.core.designsystem.component.PanelBar
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.testing.FakeRecitationPlayer
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class PlayerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()
    private val actions = PlayerActions(
        onBack = { done += "back" },
        onReadAlong = { done += "read along" },
        onTogglePlay = { done += "toggle" },
        onNext = { done += "next" },
        onPrevious = { done += "previous" },
        onSeek = { done += "seek $it" },
        onChangeReciter = { done += "change reciter" },
        onDownload = { done += "download" },
        onDownloadNow = { done += "download now" },
        onOpenDownloads = { done += "open downloads" },
    )

    private val listening = ListeningActions(
        onRepeatVerse = { done += "verse $it" },
        onRepeatRange = { done += "range $it" },
        onRangeChange = { done += "verses $it" },
        onPauseChange = { done += "pause $it" },
        onSpeedChange = { done += "speed $it" },
        onSleepChange = { done += "sleep $it" },
    )

    @Test
    fun everyListeningOptionCanBeChosen() {
        show(state().copy(options = ListeningOptions(verseTimes = Repeats.MAX, rangeTimes = Repeats.ENDLESS)))
        compose.onNodeWithText("Verse ×10").performClick()

        compose.onNodeWithContentDescription("More: Each verse").performClick()
        compose.onNodeWithContentDescription("Less: Whole range").performClick()
        compose.onNodeWithContentDescription("More: Whole range").assertIsNotEnabled()
        compose.onNodeWithContentDescription("More: From verse").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Less: To verse").performScrollTo().performClick()
        compose.onNodeWithText("As long as the verse").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Speed").performSemanticsAction(SemanticsActions.SetProgress) { it(1.5f) }
        compose.onNodeWithText("45 min").performScrollTo().performClick()
        compose.onNodeWithText("End of the range").performScrollTo().performClick()

        assertEquals(
            listOf(
                "verse ${Repeats.ENDLESS}",
                "range ${Repeats.MAX}",
                "verses 2..4",
                "verses 2..3",
                "pause VerseLength",
                "speed 1.5",
                "sleep FortyFiveMinutes",
                "sleep EndOfRange",
            ),
            done,
        )
    }

    @Test
    @Config(qualifiers = PANEL)
    fun thePanelShowsTheControlsWithoutThePage() {
        showInPanel()

        listOf("Previous verse", "Pause", "Next verse", "Close the panel")
            .forEach { compose.onNodeWithContentDescription(it).performClick() }
        compose.onNodeWithText("Change reciter").performClick()

        compose.onNodeWithContentDescription("Read along in the reader").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        assertEquals(listOf("previous", "toggle", "next", "close panel", "change reciter"), done)
    }

    @Test
    @Config(qualifiers = PANEL)
    fun theOptionsReplaceTheControlsInThePanelAndBackReturns() {
        showInPanel()

        compose.onNodeWithText("Sleep timer").performClick()
        compose.onNodeWithText("Repeat and timing").assertExists()
        compose.onNodeWithText("45 min").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Pause").assertExists()

        compose.onNodeWithText("Repeat").performClick()
        compose.onNodeWithText("Repeat and timing").assertExists()
        Espresso.pressBack()
        compose.onNodeWithContentDescription("Pause").assertExists()

        assertEquals(listOf("sleep FortyFiveMinutes"), done)
    }

    @Test
    fun theSleepChipOpensItsSection() {
        show(state())

        compose.onNodeWithText("Sleep timer").performClick()

        compose.onNodeWithText("End of the range").assertIsDisplayed()
    }

    @Test
    fun aFinishedPassageKeepsItsRange() {
        show(state().copy(finished = true))

        compose.onNodeWithContentDescription("Verses 1 to 4").performClick()

        compose.onNodeWithContentDescription("Less: To verse").assertIsNotEnabled()
    }

    @Test
    fun everyControlIsLabelled() {
        show(state())

        listOf("Read along in the reader", "Previous verse", "Pause", "Next verse", "Close the player")
            .forEach { compose.onNodeWithContentDescription(it).performClick() }

        assertEquals(listOf("read along", "previous", "toggle", "next", "back"), done)
    }

    @Test
    fun theLastVerseHasNoNext() {
        show(state().let { it.copy(playback = it.playback.copy(index = 3)) })

        compose.onNodeWithContentDescription("Next verse").assertIsNotEnabled()
    }

    @Test
    fun draggingShowsTheVerseAndReleasingSeeks() {
        show(state())
        val bar = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))

        bar.performTouchInput {
            down(percentOffset(x = 0.05f))
            repeat(10) { moveBy(Offset(width / 20f, 0f)) }
        }
        compose.onNodeWithText("Al-Baqarah 3").assertExists()
        assertTrue(done.isEmpty())

        bar.performTouchInput { up() }
        compose.waitForIdle()
        assertTrue(done.single().startsWith("seek"))
        compose.onNodeWithText("Al-Baqarah 1").assertExists()
    }

    @Test
    fun talkBackMovesTheBar() {
        show(state())

        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(20_000f) }

        assertEquals(listOf("seek 20000"), done)
    }

    @Test
    fun closesWhenNothingPlays() {
        show(PlayerUiState.NothingPlaying)

        compose.waitForIdle()

        assertEquals(listOf("back"), done)
    }

    @Test
    fun showsTheSizeBeforeDownloading() {
        show(state().copy(downloadSize = 52_400_000L))

        compose.onNodeWithText("Change reciter").performClick()
        compose.onNodeWithText("Download · 52 MB").performClick()

        assertEquals(listOf("change reciter", "download"), done)
    }

    @Test
    fun aDownloadWaitingForWifiCanStartNow() {
        show(state().copy(download = SurahDownload(0L, 1L, DownloadStatus.WaitingForWifi)))

        compose.onNodeWithText("Download now").performClick()
        compose.onNodeWithText("Waiting for Wi-Fi").performClick()

        assertEquals(listOf("download now", "open downloads"), done)
    }

    @Test
    fun theOfflineSnackbarOffersOneThing() {
        val offer = OfflineOffer.Download(Recitation.Alafasy, VerseKey(2, 5), requested = false)
        compose.setContent { OfflineSnackbar(offer, onAccept = { done += "accept $it" }) }

        compose.onNodeWithText("Verse 5 isn't on this phone yet. It plays when you're back online.").assertExists()
        compose.onNodeWithText("Download surah").performClick()

        compose.waitForIdle()
        assertEquals(listOf("accept $offer"), done)
    }

    @Test
    fun writesTimes() {
        assertEquals("0:05", formatTime(5_900))
        assertEquals("12:40", formatTime(760_000))
        assertEquals("2:00:09", formatTime(7_209_000))
    }

    private fun showInPanel() = compose.setContent {
        val bar = PanelBar(showsBack = false, onClose = { done += "close panel" })
        CompositionLocalProvider(LocalPanelBar provides bar) { PlayerScreen(state(), actions, listening) }
    }

    private companion object {
        const val PANEL = "w360dp-h700dp-xxhdpi"
    }

    private fun show(state: PlayerUiState) = compose.setContent { PlayerScreen(state, actions, listening) }

    private fun state() = PlayerUiState.Ready(
        playback = FakeRecitationPlayer.playbackOf(VerseKey(2, 1), last = 4),
        surah = Surah(2, "", "Al-Baqarah", "", 286, Revelation.Medinan, 2),
        content = MushafPageContent(
            page = QuranPage(MushafEdition.MadaniV1, 2, emptyList()),
            surahName = "",
            juz = 1,
            hizb = 1,
            verseTexts = emptyMap(),
            quarterStarts = emptyMap(),
        ),
        progress = flowOf(RecitationProgress(0L, 40_000L)),
    )
}
