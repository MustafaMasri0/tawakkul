package com.tawakkul.core.data

import com.tawakkul.core.datastore.ListeningSettingsDataSource
import com.tawakkul.core.model.VersePause
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineListeningSettingsRepository @Inject constructor(
    private val dataSource: ListeningSettingsDataSource,
) : ListeningSettingsRepository {
    override val mobileDataAllowed: Flow<Boolean> = dataSource.mobileDataAllowed

    override val playbackSpeed: Flow<Float> = dataSource.playbackSpeed

    override val versePause: Flow<VersePause> = dataSource.versePause

    override suspend fun allowMobileData() = saveIfPossible(TAG) { dataSource.allowMobileData() }

    override suspend fun setPlaybackSpeed(speed: Float) = saveIfPossible(TAG) { dataSource.setPlaybackSpeed(speed) }

    override suspend fun setVersePause(pause: VersePause) = saveIfPossible(TAG) { dataSource.setVersePause(pause) }

    private companion object {
        const val TAG = "ListeningSettings"
    }
}
