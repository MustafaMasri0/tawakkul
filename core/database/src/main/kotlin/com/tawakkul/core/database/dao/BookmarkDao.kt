package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tawakkul.core.database.model.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmark WHERE edition = :edition ORDER BY created_at DESC")
    fun observe(edition: Int): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmark WHERE edition = :edition AND surah = :surah AND ayah = :ayah AND kind = :kind")
    suspend fun delete(edition: Int, surah: Int, ayah: Int, kind: String)
}
