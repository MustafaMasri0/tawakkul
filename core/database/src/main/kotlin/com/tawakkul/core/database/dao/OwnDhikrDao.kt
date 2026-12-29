package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tawakkul.core.database.model.OwnDhikrEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OwnDhikrDao {
    @Query("SELECT * FROM own_dhikr ORDER BY id DESC")
    fun observe(): Flow<List<OwnDhikrEntity>>

    @Insert
    suspend fun insert(dhikr: OwnDhikrEntity)

    @Query(
        "UPDATE own_dhikr SET text = :text, target = :target, " +
            "times = CASE WHEN times >= :target THEN 0 ELSE times END WHERE id = :id",
    )
    suspend fun edit(id: Int, text: String, target: Int?)

    @Query("UPDATE own_dhikr SET times = CASE WHEN times + 1 >= target THEN 0 ELSE times + 1 END WHERE id = :id")
    suspend fun say(id: Int)

    @Query("UPDATE own_dhikr SET times = :times WHERE id = :id")
    suspend fun setTimes(id: Int, times: Int)

    @Query("DELETE FROM own_dhikr WHERE id = :id")
    suspend fun delete(id: Int)
}
