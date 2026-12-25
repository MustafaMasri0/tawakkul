package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.util.Log
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.download.AudioFetcher
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface AdhanDownloads {
    val saved: Flow<Set<AdhanRecording>>

    fun isSaved(recording: AdhanRecording): Boolean

    suspend fun keepReady()
}

internal class AdhanFiles @Inject constructor(@ApplicationContext private val context: Context) {
    fun savedCopyOf(recording: AdhanRecording): File? = file(recording).takeIf(File::exists)

    fun file(recording: AdhanRecording) = File(File(context.filesDir, "adhan"), recording.fileName)
}

internal fun interface AdhanFetcher {
    suspend fun fetch(address: String, file: File): Long
}

internal class RemoteAdhanFetcher @Inject constructor(private val audio: AudioFetcher) : AdhanFetcher {
    override suspend fun fetch(address: String, file: File): Long = audio.fetch(address, file)
}

@Singleton
internal class StoredAdhanDownloads @Inject constructor(
    private val files: AdhanFiles,
    private val fetcher: AdhanFetcher,
    private val scheduler: AdhanDownloadScheduler,
    private val settings: AlertSettingsRepository,
    private val listening: ListeningSettingsRepository,
    private val network: NetworkMonitor,
    @IoDispatcher private val io: CoroutineDispatcher,
) : AdhanDownloads {
    private val changes = MutableStateFlow(0)

    override val saved: Flow<Set<AdhanRecording>> =
        changes.map { AdhanRecording.entries.filterTo(mutableSetOf(), ::isSaved).toSet() }.flowOn(io)

    override fun isSaved(recording: AdhanRecording): Boolean = files.savedCopyOf(recording) != null

    override suspend fun keepReady() {
        var scheduledForWifi: Boolean? = null
        combine(
            settings.settings.map { it.missing() }.flowOn(io),
            listening.downloadsOnMobileData,
            network.connection,
        ) { missing, onMobileData, connection ->
            missing to (!onMobileData && connection != Connection.Unlimited)
        }.distinctUntilChanged().collect { (missing, needsWifi) ->
            if (missing.isNotEmpty()) {
                scheduler.schedule(needsWifi, restart = needsWifi != scheduledForWifi)
                scheduledForWifi = needsWifi
            }
        }
    }

    suspend fun run(): Boolean = withContext(io) {
        try {
            while (true) {
                val recording = settings.settings.first().missing().firstOrNull() ?: break
                save(recording)
                changes.value++
            }
            true
        } catch (error: IOException) {
            Log.w(TAG, "The adhan will be downloaded later", error)
            false
        }
    }

    private suspend fun save(recording: AdhanRecording) {
        val file = files.file(recording)
        val whole = File("${file.path}.download")
        file.parentFile?.mkdirs()
        try {
            val bytes = fetcher.fetch(recording.address, whole)
            if (bytes != recording.bytes) throw IOException("${recording.address} is a different file")
            if (!whole.renameTo(file)) throw IOException("$file could not be saved")
        } finally {
            whole.delete()
        }
    }

    private fun AlertSettings.missing() = Prayer.entries
        .filter { alerts(it).isAudible }
        .map { AdhanRecording.of(muezzin(it), it) }
        .filterNot(::isSaved)

    private companion object {
        const val TAG = "AdhanDownloads"
    }
}
