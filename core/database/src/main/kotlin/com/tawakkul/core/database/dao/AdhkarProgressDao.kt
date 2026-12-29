package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.tawakkul.core.database.model.AdhkarPlaceEntity
import com.tawakkul.core.database.model.AdhkarSaidEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AdhkarProgressDao {
    @Query("SELECT * FROM adhkar_said")
    fun observeSaid(): Flow<List<AdhkarSaidEntity>>

    @Query("SELECT * FROM adhkar_place")
    fun observePlaces(): Flow<List<AdhkarPlaceEntity>>

    @Transaction
    suspend fun say(set: String, dhikr: Int, now: Long, round: LongRange) {
        forgetSaid(set, round.first, round.last)
        forgetPlace(set, round.first, round.last)
        put(AdhkarSaidEntity(set, dhikr, (times(set, dhikr) ?: 0) + 1, now))
        touchSaid(set, now)
        place(set)?.let { put(it.copy(touchedAt = now)) }
    }

    @Transaction
    suspend fun changePlace(
        set: String,
        now: Long,
        round: LongRange,
        change: (AdhkarPlaceEntity) -> AdhkarPlaceEntity,
    ) {
        forgetSaid(set, round.first, round.last)
        forgetPlace(set, round.first, round.last)
        val place = place(set) ?: AdhkarPlaceEntity(set, dhikr = null, isDone = false, touchedAt = now)
        put(change(place).copy(touchedAt = now))
        touchSaid(set, now)
    }

    @Upsert
    suspend fun put(said: AdhkarSaidEntity)

    @Upsert
    suspend fun put(place: AdhkarPlaceEntity)

    @Query("SELECT times FROM adhkar_said WHERE adhkar_set = :set AND dhikr = :dhikr")
    suspend fun times(set: String, dhikr: Int): Int?

    @Query("SELECT * FROM adhkar_place WHERE adhkar_set = :set")
    suspend fun place(set: String): AdhkarPlaceEntity?

    @Query("DELETE FROM adhkar_said WHERE adhkar_set = :set AND touched_at NOT BETWEEN :first AND :last")
    suspend fun forgetSaid(set: String, first: Long, last: Long)

    @Query("DELETE FROM adhkar_place WHERE adhkar_set = :set AND touched_at NOT BETWEEN :first AND :last")
    suspend fun forgetPlace(set: String, first: Long, last: Long)

    @Query("UPDATE adhkar_said SET touched_at = :now WHERE adhkar_set = :set")
    suspend fun touchSaid(set: String, now: Long)
}
