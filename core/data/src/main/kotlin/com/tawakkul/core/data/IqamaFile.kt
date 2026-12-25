package com.tawakkul.core.data

import android.content.Context
import android.util.Log
import com.tawakkul.core.prayertimes.IqamaTimes
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
internal class IqamaFile @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: IqamaSource,
) {
    private val downloaded get() = File(context.filesDir, NAME)
    private val latest = MutableStateFlow<IqamaTimes?>(null)
    private val lock = Mutex()

    val times: Flow<IqamaTimes> = latest.onStart { lock.withLock { load() } }.filterNotNull()

    suspend fun refresh(): Boolean = try {
        val json = source.fetch()
        val fresh = IqamaTimes.parse(json)
        lock.withLock { if (fresh.updated >= load().updated) keep(json, fresh) }
        true
    } catch (error: IOException) {
        Log.w(TAG, "Iqama times not refreshed", error)
        false
    } catch (error: IllegalArgumentException) {
        Log.w(TAG, "The new iqama times are broken", error)
        false
    }

    private fun load(): IqamaTimes = latest.value ?: newest().also { latest.value = it }

    private fun newest(): IqamaTimes {
        val shipped = IqamaTimes.parse(context.assets.open(NAME).bufferedReader().use { it.readText() })
        val saved = savedOrNull()
        return if (saved != null && saved.updated >= shipped.updated) saved else shipped
    }

    private fun savedOrNull(): IqamaTimes? = try {
        downloaded.takeIf(File::exists)?.let { IqamaTimes.parse(it.readText()) }
    } catch (error: IOException) {
        Log.w(TAG, "The saved iqama times can't be read", error)
        null
    } catch (error: IllegalArgumentException) {
        Log.w(TAG, "The saved iqama times are broken", error)
        null
    }

    private fun keep(json: String, fresh: IqamaTimes) {
        val partial = File(context.filesDir, "$NAME.partial")
        partial.writeText(json)
        if (!partial.renameTo(downloaded)) throw IOException("Can't replace $downloaded")
        latest.value = fresh
    }

    private companion object {
        const val NAME = "iqama.json"
        const val TAG = "IqamaFile"
    }
}
