package com.tawakkul.core.data

import com.tawakkul.core.datastore.HiddenProblemsDataSource
import com.tawakkul.core.model.AlertProblem
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface HiddenProblemsRepository {
    val problems: Flow<Set<AlertProblem>>

    suspend fun update(change: (Set<AlertProblem>) -> Set<AlertProblem>): Boolean
}

internal class OfflineHiddenProblemsRepository @Inject constructor(private val dataSource: HiddenProblemsDataSource) :
    HiddenProblemsRepository {
    override val problems: Flow<Set<AlertProblem>> = dataSource.problems

    override suspend fun update(change: (Set<AlertProblem>) -> Set<AlertProblem>) =
        savedIfPossible(TAG) { dataSource.update(change) }

    private companion object {
        const val TAG = "HiddenProblems"
    }
}
