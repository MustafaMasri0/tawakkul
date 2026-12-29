package com.tawakkul.core.data

import com.tawakkul.core.database.dao.OwnDhikrDao
import com.tawakkul.core.database.model.OwnDhikrEntity
import com.tawakkul.core.model.OwnDhikr
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class OfflineOwnDhikrRepository @Inject constructor(private val dao: OwnDhikrDao) : OwnDhikrRepository {
    override val dhikr: Flow<List<OwnDhikr>> = dao.observe().map { entities ->
        entities.map { OwnDhikr(it.id, it.text, it.target, it.times) }
    }

    override suspend fun add(text: String, target: Int?) =
        save { dao.insert(OwnDhikrEntity(text = text, target = target, times = 0)) }

    override suspend fun edit(id: Int, text: String, target: Int?) = save { dao.edit(id, text, target) }

    override suspend fun say(id: Int) = save { dao.say(id) }

    override suspend fun setTimes(id: Int, times: Int) = save { dao.setTimes(id, times) }

    override suspend fun delete(id: Int) = save { dao.delete(id) }

    private suspend fun save(change: suspend () -> Unit) = withContext(NonCancellable) { saveIfPossible(TAG, change) }

    private companion object {
        const val TAG = "OwnDhikr"
    }
}
