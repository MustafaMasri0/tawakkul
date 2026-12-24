package com.tawakkul.core.data

import com.tawakkul.core.datastore.ListeningSettingsDataSource
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineListeningSettingsRepository @Inject constructor(
    private val dataSource: ListeningSettingsDataSource,
) : ListeningSettingsRepository {
    override val mobileDataAllowed: Flow<Boolean> = dataSource.mobileDataAllowed

    override val reciter: Flow<String?> = dataSource.reciter

    override val downloadsOnMobileData: Flow<Boolean> = dataSource.downloadsOnMobileData

    override suspend fun allowMobileData() = saveIfPossible(TAG) { dataSource.allowMobileData() }

    override suspend fun setReciter(reciter: String) = saveIfPossible(TAG) { dataSource.setReciter(reciter) }

    override suspend fun setDownloadsOnMobileData(allowed: Boolean) =
        saveIfPossible(TAG) { dataSource.setDownloadsOnMobileData(allowed) }

    private companion object {
        const val TAG = "ListeningSettings"
    }
}
