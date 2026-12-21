package com.tawakkul.core.testing

import com.tawakkul.core.data.BookmarkRepository
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeBookmarkRepository(bookmarks: List<Bookmark> = emptyList(), var now: Instant = Instant.EPOCH) :
    BookmarkRepository {
    val saved = MutableStateFlow(bookmarks)

    override fun bookmarks(edition: MushafEdition): Flow<List<Bookmark>> = saved

    override suspend fun add(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition) {
        saved.update { current ->
            if (current.any { it.verse == verse && it.kind == kind }) {
                current
            } else {
                listOf(Bookmark(verse, kind, now)) + current
            }
        }
    }

    override suspend fun remove(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition) {
        saved.update { current -> current.filterNot { it.verse == verse && it.kind == kind } }
    }
}
