package com.tawakkul.core.audio

import com.tawakkul.core.data.ListeningSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ReciterChoice @Inject constructor(private val settings: ListeningSettingsRepository) {
    val recitation: Flow<Recitation> = settings.reciter
        .map { name -> Recitation.entries.find { it.name == name } ?: Recitation.Alafasy }
        .distinctUntilChanged()

    suspend fun choose(recitation: Recitation) = settings.setReciter(recitation.name)
}
