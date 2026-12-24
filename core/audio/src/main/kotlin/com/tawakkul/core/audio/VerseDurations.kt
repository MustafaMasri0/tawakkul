package com.tawakkul.core.audio

import android.content.Context
import com.tawakkul.core.database.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
internal class VerseDurations @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private var loaded: Pair<Recitation, List<List<Long>>>? = null

    suspend fun of(recitation: Recitation): List<List<Long>> =
        loaded?.takeIf { it.first == recitation }?.second ?: withContext(dispatcher) { read(recitation) }
            .also { loaded = recitation to it }

    private fun read(recitation: Recitation) =
        context.assets.open("durations/${recitation.folder}.txt").bufferedReader().useLines { surahs ->
            surahs.map { surah -> surah.split(' ').map(String::toLong) }.toList()
        }
}
