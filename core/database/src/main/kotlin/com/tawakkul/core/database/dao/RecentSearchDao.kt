package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.tawakkul.core.database.model.RecentSearchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentSearchDao {
    @Query("SELECT `query` FROM recent_search ORDER BY id DESC")
    fun observe(): Flow<List<String>>

    @Transaction
    suspend fun add(search: RecentSearchEntity, keep: Int) {
        insert(search)
        trim(keep)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(search: RecentSearchEntity)

    @Query(
        "DELETE FROM recent_search WHERE id NOT IN (SELECT id FROM recent_search ORDER BY id DESC LIMIT :keep)",
    )
    suspend fun trim(keep: Int)

    @Query("DELETE FROM recent_search WHERE `query` = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM recent_search")
    suspend fun clear()
}
