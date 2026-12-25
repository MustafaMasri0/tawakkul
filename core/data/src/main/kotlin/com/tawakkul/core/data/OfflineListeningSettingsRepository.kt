package com.tawakkul.core.data

import com.tawakkul.core.datastore.ListeningSettingsDataSource
import com.tawakkul.core.model.VersePause
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineListeningSettingsRepository @Inject constructor(
    private val dataSource: ListeningSettingsDataSource,
) : ListeningSettingsRepository {
    override val mobileDataAllowed: Flow<Boolean> = dataSource.mobileDataAllowed

    override val reciter: Flow<String?> = dataSource.reciter

    override val downloadsOnMobileData: Flow<Boolean> = dataSource.downloadsOnMobileData

    override val playbackSpeed: Flow<Float> = dataSource.playbackSpeed

    override val versePause: Flow<VersePause> = dataSource.versePause

    override val wordHighlight: Flow<Boolean> = dataSource.wordHighlight

    override suspend fun allowMobileData() = saveIfPossible(TAG) { dataSource.allowMobileData() }

    override suspend fun setReciter(reciter: String) = saveIfPossible(TAG) { dataSource.setReciter(reciter) }

    override suspend fun setDownloadsOnMobileData(allowed: Boolean) =
        saveIfPossible(TAG) { dataSource.setDownloadsOnMobileData(allowed) }

    override suspend fun setPlaybackSpeed(speed: Float) = saveIfPossible(TAG) { dataSource.setPlaybackSpeed(speed) }

    override suspend fun setVersePause(pause: VersePause) = saveIfPossible(TAG) { dataSource.setVersePause(pause) }

    override suspend fun setWordHighlight(shown: Boolean) = saveIfPossible(TAG) { dataSource.setWordHighlight(shown) }

    private companion object {
        const val TAG = "ListeningSettings"
    }
}
