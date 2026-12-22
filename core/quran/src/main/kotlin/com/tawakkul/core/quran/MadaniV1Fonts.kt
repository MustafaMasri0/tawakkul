package com.tawakkul.core.quran

import android.content.res.AssetManager
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.tawakkul.core.model.MushafEdition

object MadaniV1Fonts {
    private const val DIRECTORY = "fonts/madani_v1"
    private const val SURAH_GLYPH_BASE = 0xE000
    private const val PAGE_DIGITS = 3
    private const val OPENING_PAGES_SCALE = 4f / 3

    const val SURAH_WORD_GLYPH = "\uE000"
    const val BASMALA_GLYPHS = "#\"!"

    fun pageFontPath(page: Int): String {
        require(page in MushafEdition.MadaniV1.pages) { "page $page is outside ${MushafEdition.MadaniV1.pages}" }
        return "$DIRECTORY/p${page.toString().padStart(PAGE_DIGITS, '0')}.ttf"
    }

    const val SURAH_NAMES_FONT_PATH = "$DIRECTORY/surah_names.ttf"
    const val BASMALA_FONT_PATH = "$DIRECTORY/basmala.ttf"

    fun surahNameGlyph(surah: Int): String = String(Character.toChars(SURAH_GLYPH_BASE + surah))

    fun pageFontFamily(page: Int, assets: AssetManager): FontFamily = FontFamily(Font(pageFontPath(page), assets))

    fun textScale(page: Int): Float = if (page <= 2) OPENING_PAGES_SCALE else 1f

    fun surahNamesFontFamily(assets: AssetManager): FontFamily = FontFamily(Font(SURAH_NAMES_FONT_PATH, assets))

    fun basmalaFontFamily(assets: AssetManager): FontFamily = FontFamily(Font(BASMALA_FONT_PATH, assets))
}
