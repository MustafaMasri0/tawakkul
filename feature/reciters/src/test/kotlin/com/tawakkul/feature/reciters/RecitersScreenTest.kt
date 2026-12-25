package com.tawakkul.feature.reciters

import android.content.Context
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class RecitersScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val done = mutableListOf<String>()

    @Test
    fun choosesAndSamples() {
        showReciters()
        compose.onNodeWithText("Mishary Rashid Alafasy").assertIsSelected()

        compose.onNodeWithText("Saud Al-Shuraim").performClick()
        compose.onNodeWithContentDescription("Play a sample of Saud Al-Shuraim, Murattal").performClick()

        assertEquals(listOf("choose Shuraim", "sample Shuraim"), done)
    }

    @Test
    fun filtersAndSearches() {
        showReciters()

        compose.onNodeWithText("Downloaded").performClick()
        compose.onNodeWithText("Nothing downloaded yet.").assertExists()

        compose.onNodeWithText("All").performClick()
        compose.onNodeWithContentDescription("Search reciters").performClick()
        compose.onNodeWithText("Search reciters").performTextInput("minsh")
        compose.onNodeWithText("Mishary Rashid Alafasy").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close the search").performClick()
        compose.onNodeWithText("Mishary Rashid Alafasy").assertExists()
    }

    @Test
    @Config(qualifiers = "ar")
    fun findsAnArabicNameTypedWithoutTheHamza() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        showReciters()

        compose.onNodeWithContentDescription(context.getString(R.string.reciters_search)).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("ابو بكر")

        compose.onNodeWithText("أبو بكر الشاطري").assertExists()
    }

    @Test
    fun turnsTheWordHighlightOff() {
        compose.setContent {
            DownloadsScreen(
                state = DownloadsUiState.Ready(
                    chosen = Recitation.Alafasy,
                    wordHighlight = true,
                    onMobileData = false,
                    reciters = emptyList(),
                ),
                onBack = {},
                onChangeReciter = {},
                onOpen = {},
                onWordHighlightChange = { done += "highlight $it" },
                onMobileDataChange = {},
            )
        }

        compose.onNodeWithText("Highlight each word").performClick()

        assertEquals(listOf("highlight false"), done)
    }

    @Test
    fun downloadsCancelsAndDeletes() {
        val surahs = listOf("Al-Fatihah", "Al-Baqarah", "Ali 'Imran").mapIndexed { index, name ->
            Surah(index + 1, "", name, name, 7, Revelation.Meccan, 1)
        }
        val size = 5_000_000L
        compose.setContent {
            SurahDownloadsScreen(
                SurahDownloadsUiState.Ready(
                    Recitation.Husary,
                    listOf(
                        SurahRow(surahs[0], size),
                        SurahRow(surahs[1], size, SurahDownload(1L, size, DownloadStatus.Downloading)),
                        SurahRow(surahs[2], size, SurahDownload(size, size, DownloadStatus.Saved)),
                    ),
                ),
                SurahDownloadsActions(onDownload = { done += "download $it" }, onRemove = { done += "remove $it" }),
            )
        }

        compose.onNodeWithContentDescription("Download Al-Fatihah, 5.0 MB").performClick()
        compose.onNodeWithContentDescription("Cancel downloading Al-Baqarah").performClick()
        compose.onNodeWithContentDescription("Delete Ali 'Imran").performClick()
        assertEquals(listOf("download 1", "remove 2"), done)

        compose.onNodeWithText("Delete").performClick()
        assertEquals("remove 3", done.last())
    }

    private fun showReciters() = compose.setContent {
        RecitersScreen(
            state = RecitersUiState.Ready(
                Recitation.entries.map { ReciterRow(it, chosen = it == Recitation.Alafasy) },
            ),
            onBack = {},
            onChoose = { done += "choose ${it.name}" },
            onToggleSample = { done += "sample ${it.name}" },
        )
    }
}
