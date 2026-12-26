package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.util.Log
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.download.AudioFetcher
import com.tawakkul.core.audio.download.unfinishedCopies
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface AdhanDownloads {
    val saved: Flow<Set<AdhanRecording>>

    val failed: Flow<Set<AdhanRecording>>

    fun isSaved(recording: AdhanRecording): Boolean

    suspend fun keepReady()
}

internal class AdhanFiles @Inject constructor(@ApplicationContext private val context: Context) {
    fun savedCopyOf(recording: AdhanRecording): File? = file(recording).takeIf(File::exists)

    fun file(recording: AdhanRecording) = File(File(context.filesDir, "adhan"), recording.fileName)

    fun download(recording: AdhanRecording) = File("${file(recording).path}.download")
}

internal fun interface AdhanFetcher {
    suspend fun fetch(address: String, file: File, bytes: Long): Long
}

internal class RemoteAdhanFetcher @Inject constructor(private val audio: AudioFetcher) : AdhanFetcher {
    override suspend fun fetch(address: String, file: File, bytes: Long): Long = audio.fetch(address, file, bytes)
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
    private val failedFiles = MutableStateFlow(emptySet<String>())
    private val running = Mutex()

    override val saved: Flow<Set<AdhanRecording>> =
        changes.map { AdhanRecording.entries.filterTo(mutableSetOf(), ::isSaved).toSet() }.flowOn(io)

    override val failed: Flow<Set<AdhanRecording>> =
        failedFiles.map { names -> AdhanRecording.entries.filterTo(mutableSetOf()) { it.fileName in names } }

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
                scheduler.schedule(needsWifi, restart = needsWifi != scheduledForWifi || failedFiles.value.isNotEmpty())
                scheduledForWifi = needsWifi
            }
        }
    }

    suspend fun run(): Boolean = withContext(io) {
        running.withLock {
            val tried = mutableSetOf<String>()
            while (true) {
                val recording = settings.settings.first().missing().firstOrNull { it.fileName !in tried } ?: break
                tried += recording.fileName
                if (recording.addresses.any { save(recording, it) }) {
                    failedFiles.update { it - recording.fileName }
                    changes.update { it + 1 }
                } else {
                    failedFiles.update { it + recording.fileName }
                }
            }
            forgetUnneededDownloads()
            tried.none { it in failedFiles.value }
        }
    }

    private suspend fun save(recording: AdhanRecording, address: String): Boolean {
        val file = files.file(recording)
        val whole = files.download(recording)
        file.parentFile?.mkdirs()
        return try {
            val bytes = fetcher.fetch(address, whole, recording.bytes)
            if (bytes != recording.bytes) throw IOException("$address is a different file")
            if (!whole.renameTo(file)) throw IOException("$file could not be saved")
            true
        } catch (error: IOException) {
            Log.w(TAG, "No adhan from $address", error)
            false
        } finally {
            whole.delete()
        }
    }

    private suspend fun forgetUnneededDownloads() {
        val needed = settings.settings.first().missing().mapTo(mutableSetOf()) { it.fileName }
        AdhanRecording.entries.filter { it.fileName !in needed }
            .forEach { files.download(it).unfinishedCopies().forEach(File::delete) }
    }

    private fun AlertSettings.missing() = Prayer.entries
        .filter { alerts(it).isAudible }
        .map { AdhanRecording.of(muezzin(it), it) }
        .filterNot(::isSaved)

    private companion object {
        const val TAG = "AdhanDownloads"
    }
}
