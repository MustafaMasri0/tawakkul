package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.tawakkul.core.database.model.RecentPlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentPlaceDao {
    @Query("SELECT * FROM recent_place WHERE edition = :edition ORDER BY id DESC")
    fun observe(edition: Int): Flow<List<RecentPlaceEntity>>

    @Transaction
    suspend fun add(place: RecentPlaceEntity, keep: Int) {
        insert(place)
        trim(place.edition, keep)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(place: RecentPlaceEntity)

    @Query(
        "DELETE FROM recent_place WHERE edition = :edition AND id NOT IN " +
            "(SELECT id FROM recent_place WHERE edition = :edition ORDER BY id DESC LIMIT :keep)",
    )
    suspend fun trim(edition: Int, keep: Int)
}
