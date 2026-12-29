package com.tawakkul.core.testing

import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAdhkarProgressRepository(
    sets: Map<AdhkarSet, List<SetDhikr>> = emptyMap(),
    moment: AdhkarSet = AdhkarSet.Morning,
) : AdhkarProgressRepository {
    override val daily = MutableStateFlow(
        DailyAdhkar(AdhkarSet.entries.map { SetProgress(it, sets[it].orEmpty()) }, moment),
    )

    override suspend fun say(set: AdhkarSet, dhikr: Dhikr) =
        change(set) { it.copy(said = it.said + (dhikr.id to (it.said[dhikr.id] ?: 0) + 1)) }

    override suspend fun moveTo(set: AdhkarSet, dhikr: Dhikr) = change(set) { it.copy(place = dhikr.id) }

    override suspend fun markDone(set: AdhkarSet, isDone: Boolean) = change(set) { it.copy(isMarkedDone = isDone) }

    fun startNewRound(set: AdhkarSet, at: Instant) =
        change(set) { SetProgress(set, it.dhikr, prayer = it.prayer, round = at) }

    fun change(set: AdhkarSet, change: (SetProgress) -> SetProgress) =
        daily.update { daily -> daily.copy(sets = daily.sets.map { if (it.set == set) change(it) else it }) }
}
