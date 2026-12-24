package com.tawakkul.feature.reader

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.quran.MushafPage
import com.tawakkul.core.quran.mushafPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class MushafPageDirectionTest {
    @get:Rule
    val compose = createComposeRule()

    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private var shown by mutableIntStateOf(STARTS_A_JUZ)
    private lateinit var view: View

    @Before
    fun showAPage() {
        val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val repository = OfflineQuranRepository(database.quranDao())
        val pages = runBlocking { (SHORT_VERSES + STARTS_A_JUZ).associateWith { repository.mushafPage(it) } }
        database.close()
        assertTrue(pages.getValue(STARTS_A_JUZ).quarterStarts.any { (_, quarter) -> quarter.startsJuz })
        compose.setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme {
                    MushafPage(
                        content = pages.getValue(shown),
                        top = 100.dp,
                        bottom = 50.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    @Test
    fun looksTheSameInBothLayoutDirections() {
        val leftToRight = drawn()

        direction = LayoutDirection.Rtl

        assertTrue(leftToRight.sameAs(drawn()))
    }

    @Test
    fun versesCoverTheirWordsInBothLayoutDirections() {
        val leftToRight = verseBounds()

        direction = LayoutDirection.Rtl

        assertEquals(leftToRight, verseBounds())
    }

    @Test
    fun noVerseHidesAnotherFromTalkBack() {
        direction = LayoutDirection.Rtl

        SHORT_VERSES.forEach { page ->
            shown = page
            val hidden = verses().filter {
                view.accessibilityNodeProvider.createAccessibilityNodeInfo(it.id)?.contentDescription == null
            }
            assertEquals("page $page", emptyList<Rect>(), hidden.map { it.boundsInRoot })
        }
    }

    private fun drawn(): Bitmap {
        compose.waitForIdle()
        return compose.runOnIdle {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
    }

    private fun verseBounds(): List<Rect> = verses().map { it.boundsInRoot }

    private fun verses(): List<SemanticsNode> {
        compose.waitForIdle()
        return compose.onAllNodesWithContentDescription(", verse ", substring = true)
            .fetchSemanticsNodes()
            .also { assertTrue(it.isNotEmpty()) }
    }

    private companion object {
        const val STARTS_A_JUZ = 22
        val SHORT_VERSES = listOf(1, 2, 50, 585, 600, 604)
    }
}
