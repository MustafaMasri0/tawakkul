package com.tawakkul.core.testing

import com.tawakkul.core.data.AlertArrivalsRepository
import com.tawakkul.core.model.AlertArrivals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAlertArrivalsRepository : AlertArrivalsRepository {
    override val arrivals = MutableStateFlow(AlertArrivals())

    override suspend fun update(change: (AlertArrivals) -> AlertArrivals) = arrivals.update(change)
}
