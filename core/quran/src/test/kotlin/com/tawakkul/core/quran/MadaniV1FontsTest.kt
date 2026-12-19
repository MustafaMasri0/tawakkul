package com.tawakkul.core.quran

import org.junit.Assert.assertEquals
import org.junit.Test

class MadaniV1FontsTest {
    @Test
    fun namesEachPageFontByItsPaddedNumber() {
        assertEquals("fonts/madani_v1/p001.ttf", MadaniV1Fonts.pageFontPath(1))
        assertEquals("fonts/madani_v1/p604.ttf", MadaniV1Fonts.pageFontPath(604))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPagesOutsideTheMushaf() {
        MadaniV1Fonts.pageFontPath(605)
    }

    @Test
    fun mapsSurahNumbersToTheirNameGlyphs() {
        assertEquals("\uE001", MadaniV1Fonts.surahNameGlyph(1))
        assertEquals("\uE010", MadaniV1Fonts.surahNameGlyph(10))
        assertEquals("\uE114", MadaniV1Fonts.surahNameGlyph(114))
    }
}
