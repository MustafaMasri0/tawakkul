package com.tawakkul.core.data

import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.VerseKey
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineBookmarkRepository @Inject constructor(private val dao: BookmarkDao, private val clock: Clock) :
    BookmarkRepository {
    override fun bookmarks(edition: MushafEdition): Flow<List<Bookmark>> = dao.observe(edition.id).map { entities ->
        entities.mapNotNull { entity ->
            BookmarkKind.entries.firstOrNull { it.name == entity.kind }?.let { kind ->
                Bookmark(
                    verse = VerseKey(entity.surah, entity.ayah),
                    kind = kind,
                    created = Instant.ofEpochMilli(entity.createdAt),
                )
            }
        }
    }

    override suspend fun add(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition) {
        saveIfPossible(TAG) {
            dao.insert(
                BookmarkEntity(
                    edition = edition.id,
                    surah = verse.surah,
                    ayah = verse.ayah,
                    kind = kind.name,
                    createdAt = clock.millis(),
                ),
            )
        }
    }

    override suspend fun remove(verse: VerseKey, kind: BookmarkKind, edition: MushafEdition) {
        saveIfPossible(TAG) { dao.delete(edition.id, verse.surah, verse.ayah, kind.name) }
    }

    private companion object {
        const val TAG = "Bookmarks"
    }
}
