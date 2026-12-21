package com.tawakkul.core.data

import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    fun bookmarks(edition: MushafEdition = MushafEdition.MadaniV1): Flow<List<Bookmark>>

    suspend fun add(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition = MushafEdition.MadaniV1)

    suspend fun remove(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition = MushafEdition.MadaniV1)
}
