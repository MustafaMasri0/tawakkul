package com.tawakkul.feature.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.tawakkul.core.audio.RecitationProgress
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
    )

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
    fun writesTimes() {
        assertEquals("0:05", formatTime(5_900))
        assertEquals("12:40", formatTime(760_000))
        assertEquals("2:00:09", formatTime(7_209_000))
    }

    private fun show(state: PlayerUiState) = compose.setContent { PlayerScreen(state, actions) }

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
