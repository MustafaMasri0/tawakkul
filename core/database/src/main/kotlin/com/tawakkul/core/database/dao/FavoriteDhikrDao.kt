package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tawakkul.core.database.model.FavoriteDhikrEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDhikrDao {
    @Query("SELECT dhikr FROM favorite_dhikr ORDER BY saved_at DESC, dhikr")
    fun observe(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteDhikrEntity)

    @Query("DELETE FROM favorite_dhikr WHERE dhikr = :dhikr")
    suspend fun delete(dhikr: Int)
}
