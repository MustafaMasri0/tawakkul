package com.tawakkul.core.quran

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.database.di.quranDatabaseBuilder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class FlowTextSizeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theOpeningPagesReadAtTheSizeOfTheRest() {
        val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val repository = OfflineQuranRepository(database.quranDao())
        val pages = runBlocking { listOf(1, 2, 3).map { repository.page(it) } }
        database.close()
        val markerWidths = mutableMapOf<Int, Float>()
        compose.setContent {
            pages.forEach { page ->
                val layout = layoutFlow(
                    blocks = page.flowBlocks(),
                    geometry = PageGeometry.flowing(width = 1000f, fontSize = 100f, lineSpacing = 2f),
                    justified = false,
                    fonts = rememberPageFonts(page.number),
                    measurer = rememberTextMeasurer(),
                    density = LocalDensity.current,
                )
                markerWidths[page.number] = layout.glyphs.first { it.isVerseEnd }.bounds.width
            }
        }
        compose.waitForIdle()

        val usual = markerWidths.getValue(3)
        assertEquals(usual, markerWidths.getValue(1), usual * TOLERANCE)
        assertEquals(usual, markerWidths.getValue(2), usual * TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 0.05f
    }
}
