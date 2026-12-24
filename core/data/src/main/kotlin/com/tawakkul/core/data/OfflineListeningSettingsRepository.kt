package com.tawakkul.core.data

import com.tawakkul.core.datastore.ListeningSettingsDataSource
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineListeningSettingsRepository @Inject constructor(
    private val dataSource: ListeningSettingsDataSource,
) : ListeningSettingsRepository {
    override val mobileDataAllowed: Flow<Boolean> = dataSource.mobileDataAllowed

    override suspend fun allowMobileData() = saveIfPossible(TAG) { dataSource.allowMobileData() }

    private companion object {
        const val TAG = "ListeningSettings"
    }
}
