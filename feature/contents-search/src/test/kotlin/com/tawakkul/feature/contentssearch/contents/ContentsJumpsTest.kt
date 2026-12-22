package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import com.tawakkul.feature.contentssearch.recents.jump
import java.time.Instant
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
    fun opensARecentPlaceWithoutHighlight() {
        val place = RecentPlaceCard(ContentsFixtures.surahs[1], VerseKey(2, 255), page = 42, juz = 3, Instant.EPOCH)

        assertEquals(ReaderRoute(VerseKey(2, 255), highlight = false), place.jump())
    }

    @Test
    fun opensAVerseBookmarkWithItsVerseHighlighted() {
        val place = SavedPlace(VerseKey(2, 255), BookmarkKind.Verse, Instant.EPOCH, page = 42, juz = 3)

        assertEquals(ReaderRoute(VerseKey(2, 255), highlight = true), place.jump())
    }

    @Test
    fun opensAPageBookmarkOnItsPageWithoutHighlight() {
        val place = SavedPlace(VerseKey(2, 253), BookmarkKind.Page, Instant.EPOCH, page = 42, juz = 3)

        assertEquals(ReaderRoute(VerseKey(2, 253), highlight = false), place.jump())
    }
}
