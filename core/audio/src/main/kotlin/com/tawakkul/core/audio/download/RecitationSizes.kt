package com.tawakkul.core.audio.download

import android.content.Context
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.database.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

fun interface RecitationSizes {
    suspend fun of(recitation: Recitation): List<Long>
}

@Singleton
internal class ShippedRecitationSizes @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) : RecitationSizes {
    private val loaded = ConcurrentHashMap<Recitation, List<Long>>()

    override suspend fun of(recitation: Recitation): List<Long> =
        loaded[recitation] ?: withContext(dispatcher) { read(recitation) }.also { loaded[recitation] = it }

    private fun read(recitation: Recitation) =
        context.assets.open("sizes/${recitation.folder}.txt").bufferedReader().useLines { surahs ->
            surahs.map(String::toLong).toList()
        }
}
