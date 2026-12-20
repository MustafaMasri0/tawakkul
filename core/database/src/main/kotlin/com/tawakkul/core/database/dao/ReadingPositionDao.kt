package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.tawakkul.core.database.model.ReadingPositionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingPositionDao {
    @Query("SELECT * FROM reading_position WHERE edition = :edition")
    fun observe(edition: Int): Flow<ReadingPositionEntity?>

    @Upsert
    suspend fun save(position: ReadingPositionEntity)
}
