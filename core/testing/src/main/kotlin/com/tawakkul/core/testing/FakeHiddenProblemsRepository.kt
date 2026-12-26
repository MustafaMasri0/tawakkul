package com.tawakkul.core.testing

import com.tawakkul.core.data.HiddenProblemsRepository
import com.tawakkul.core.model.AlertProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeHiddenProblemsRepository : HiddenProblemsRepository {
    override val problems = MutableStateFlow(emptySet<AlertProblem>())

    override suspend fun update(change: (Set<AlertProblem>) -> Set<AlertProblem>): Boolean {
        problems.update(change)
        return true
    }
}
