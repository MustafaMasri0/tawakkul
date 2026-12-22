package com.tawakkul.core.quran

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.designsystem.theme.TawakkulTheme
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
    private lateinit var view: View

    @Before
    fun showAPageThatStartsAJuz() {
        val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val content = runBlocking { OfflineQuranRepository(database.quranDao()).mushafPage(PAGE) }
        database.close()
        assertTrue(content.quarterStarts.any { (_, quarter) -> quarter.startsJuz })
        compose.setContent {
            view = LocalView.current
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme {
                    MushafPage(content = content, top = 100.dp, bottom = 50.dp, modifier = Modifier.fillMaxSize())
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

    private fun drawn(): Bitmap {
        compose.waitForIdle()
        return compose.runOnIdle {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
        }
    }

    private fun verseBounds(): List<Rect> {
        compose.waitForIdle()
        return compose.onAllNodesWithContentDescription(", verse ", substring = true)
            .fetchSemanticsNodes()
            .map { it.boundsInRoot }
            .also { assertTrue(it.isNotEmpty()) }
    }

    private companion object {
        const val PAGE = 22
    }
}
