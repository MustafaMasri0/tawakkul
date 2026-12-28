package com.tawakkul.core.data

import com.tawakkul.core.datastore.AlertArrivalsDataSource
import com.tawakkul.core.model.AlertArrivals
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface AlertArrivalsRepository {
    val arrivals: Flow<AlertArrivals>

    suspend fun update(change: (AlertArrivals) -> AlertArrivals)
}

internal class OfflineAlertArrivalsRepository @Inject constructor(private val dataSource: AlertArrivalsDataSource) :
    AlertArrivalsRepository {
    override val arrivals: Flow<AlertArrivals> = dataSource.arrivals

    override suspend fun update(change: (AlertArrivals) -> AlertArrivals) =
        saveIfPossible("AlertArrivals") { dataSource.update(change) }
}
