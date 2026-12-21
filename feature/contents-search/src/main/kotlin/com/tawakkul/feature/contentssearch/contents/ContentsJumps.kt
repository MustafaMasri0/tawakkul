package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute

internal fun Surah.jump() = ReaderRoute(verse = VerseKey(number, 1))

internal fun Juz.jump() = ReaderRoute(verse = start)

internal fun HizbQuarter.jump() = ReaderRoute(verse = start, highlight = true)

internal fun PageSummary.jump() = ReaderRoute(verse = firstVerse)

internal fun continueReading() = ReaderRoute()

internal fun SavedPlace.jump() = ReaderRoute(verse = verse, highlight = kind == BookmarkKind.Verse)
