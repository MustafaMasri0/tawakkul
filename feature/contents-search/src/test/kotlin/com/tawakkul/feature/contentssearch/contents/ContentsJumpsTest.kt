package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentsJumpsTest {
    @Test
    fun opensASurahAtItsFirstVerseWithoutHighlight() {
        assertEquals(ReaderRoute(VerseKey(2, 1), highlight = false), ContentsFixtures.surahs[1].jump())
    }

    @Test
    fun opensAJuzAtItsStartWithoutHighlight() {
        assertEquals(ReaderRoute(VerseKey(2, 253), highlight = false), ContentsFixtures.juzs[2].jump())
    }

    @Test
    fun highlightsTheFirstVerseOfAQuarter() {
        assertEquals(ReaderRoute(VerseKey(2, 26), highlight = true), ContentsFixtures.juzs[0].quarters[1].jump())
    }

    @Test
    fun opensAPageAtItsFirstVerseWithoutHighlight() {
        assertEquals(ReaderRoute(VerseKey(112, 1), highlight = false), ContentsFixtures.pageSummaries.last().jump())
    }

    @Test
    fun continuesAtTheReadingPosition() {
        assertEquals(ReaderRoute(), continueReading())
    }
}
