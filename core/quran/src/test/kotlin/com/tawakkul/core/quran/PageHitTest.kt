package com.tawakkul.core.quran

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xxhdpi")
class PageHitTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var layout: PageLayout

    @Before
    fun layOutPage42() {
        val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val page = runBlocking { OfflineQuranRepository(database.quranDao()).page(PAGE) }
        database.close()
        compose.setContent {
            val assets = LocalContext.current.assets
            val fonts = PageFonts(
                page = MadaniV1Fonts.pageFontFamily(PAGE, assets),
                surahNames = MadaniV1Fonts.surahNamesFontFamily(assets),
                basmala = MadaniV1Fonts.basmalaFontFamily(assets),
            )
            val geometry = PageGeometry.filling(WIDTH, HEIGHT, TOP, BOTTOM)
            layout = layoutPage(page, geometry, fonts, rememberTextMeasurer(), LocalDensity.current)
        }
        compose.waitForIdle()
    }

    @Test
    fun findsTheVerseUnderAWord() {
        val word = layout.glyphs.first { it.verse == AYAT_AL_KURSI && !it.isVerseEnd }

        assertEquals(PageHit(AYAT_AL_KURSI, onMarker = false), layout.hit(word.bounds.center))
    }

    @Test
    fun knowsWhenTheVerseNumberMarkerIsTapped() {
        val marker = layout.glyphs.first { it.verse == AYAT_AL_KURSI && it.isVerseEnd }

        assertEquals(PageHit(AYAT_AL_KURSI, onMarker = true), layout.hit(marker.bounds.center))
    }

    @Test
    fun ignoresTheMarginsAboveTheLines() {
        assertNull(layout.hit(Offset(WIDTH / 2, TOP / 2)))
        assertNull(layout.hit(Offset(1f, layout.geometry.lineTop(5))))
    }

    private companion object {
        const val PAGE = 42
        const val WIDTH = 1170f
        const val HEIGHT = 2532f
        const val TOP = 300f
        const val BOTTOM = 160f
        val AYAT_AL_KURSI = VerseKey(2, 255)
    }
}
