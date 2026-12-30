package com.tawakkul.core.testing

import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.OwnDhikr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeOwnDhikrRepository(vararg dhikr: OwnDhikr) : OwnDhikrRepository {
    override val dhikr = MutableStateFlow(dhikr.toList())
    var canSave = true

    override suspend fun add(text: String, target: Int?): Boolean {
        if (canSave) {
            dhikr.update { all -> listOf(OwnDhikr((all.maxOfOrNull(OwnDhikr::id) ?: 0) + 1, text, target)) + all }
        }
        return canSave
    }

    override suspend fun edit(id: Int, text: String, target: Int?): Boolean {
        if (canSave) change(id) { it.copy(text = text, target = target, times = it.times.fresh(target)) }
        return canSave
    }

    override suspend fun say(id: Int) = change(id) { it.copy(times = (it.times + 1).fresh(it.target)) }

    override suspend fun setTimes(id: Int, times: Int) = change(id) { it.copy(times = times) }

    override suspend fun delete(id: Int) = dhikr.update { all -> all.filterNot { it.id == id } }

    private fun Int.fresh(target: Int?) = if (target != null && this >= target) 0 else this

    private fun change(id: Int, change: (OwnDhikr) -> OwnDhikr) =
        dhikr.update { all -> all.map { if (it.id == id) change(it) else it } }
}
