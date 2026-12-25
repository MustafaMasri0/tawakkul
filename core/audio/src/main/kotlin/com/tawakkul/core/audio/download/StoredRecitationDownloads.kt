package com.tawakkul.core.audio.download

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.database.di.IoDispatcher
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions")
@Singleton
internal class StoredRecitationDownloads @Inject constructor(
    private val files: RecitationFiles,
    private val sizes: RecitationSizes,
    private val fetcher: AudioFetcher,
    private val scheduler: DownloadScheduler,
    private val quran: QuranRepository,
    private val network: NetworkMonitor,
    private val settings: ListeningSettingsRepository,
    @AudioScope private val scope: CoroutineScope,
    @IoDispatcher private val io: CoroutineDispatcher,
) : RecitationDownloads {
    private val requests = MutableStateFlow<Map<SurahRecitation, Request>?>(null)
    private val work = MutableStateFlow(Work())
    private val changes = Mutex()
    private val running = Mutex()
    private var scheduledForWifi: Boolean? = null

    override val downloads: Flow<Downloads> = combine(
        requests.filterNotNull(),
        work,
        network.connection,
        settings.downloadsOnMobileData,
    ) { requests, work, connection, onMobileData ->
        Downloads(
            requests.mapValues { (surah, request) ->
                SurahDownload(request.bytes, request.size, statusOf(surah, request, work, connection, onMobileData))
            },
        )
    }.stateIn(scope, SharingStarted.Eagerly, null).filterNotNull()

    init {
        scope.launch {
            requests.value = withContext(io) { files.requested() }.associateWith { read(it) }
            schedule()
            combine(network.connection, settings.downloadsOnMobileData, ::Pair)
                .distinctUntilChanged()
                .drop(1)
                .collect { schedule() }
        }
    }

    override fun download(recitation: Recitation, surahs: Collection<Int>) = change {
        add(surahs.map { SurahRecitation(recitation, it) } - it.keys, files::request)
    }

    override fun downloadNow(recitation: Recitation, surahs: Collection<Int>) = change {
        add(surahs.map { SurahRecitation(recitation, it) }, files::allowOnAnyNetwork)
    }

    override fun remove(recitation: Recitation, surahs: Collection<Int>) = change {
        val removed = surahs.mapTo(mutableSetOf()) { SurahRecitation(recitation, it) }
        requests.update { it.orEmpty() - removed }
        work.first { it.active !in removed }
        withContext(io) { files.remove(removed) }
        retry()
    }

    suspend fun run(): Boolean = running.withLock {
        requests.filterNotNull().first()
        work.update { Work(running = true) }
        var started = false
        try {
            while (true) {
                saveWhileAllowed(next() ?: break)
                started = true
            }
        } finally {
            work.update { it.copy(active = null, running = false) }
        }
        val repeatsItself = !started && pending().isNotEmpty() && scheduledForWifi == needsWifi()
        val succeeded = work.value.failed.isEmpty() && !repeatsItself
        if (succeeded) schedule()
        succeeded
    }

    private fun change(edit: suspend (Map<SurahRecitation, Request>) -> Unit) {
        scope.launch {
            changes.withLock {
                edit(requests.filterNotNull().first())
            }
        }
    }

    private suspend fun add(surahs: List<SurahRecitation>, note: (SurahRecitation) -> Unit) {
        val noted = withContext(io) {
            try {
                surahs.forEach(note)
                true
            } catch (_: IOException) {
                false
            }
        }
        val added = surahs.associateWith { read(it) }
        requests.update { it.orEmpty() + added }
        if (noted) retry() else work.update { it.copy(full = true) }
    }

    private suspend fun retry() {
        work.update { it.copy(failed = emptySet(), full = false) }
        schedule()
    }

    private suspend fun schedule() {
        if (pending().isEmpty() || work.value.running || work.value.full) return
        val needsWifi = needsWifi()
        scheduledForWifi = needsWifi
        scheduler.schedule(needsWifi)
    }

    private fun pending() = requests.value.orEmpty().values.filterNot { it.saved }

    private suspend fun needsWifi() = pending().none { it.now } &&
        !settings.downloadsOnMobileData.first() &&
        network.connection.first() != Connection.Unlimited

    private suspend fun read(surah: SurahRecitation): Request {
        val size = sizes.of(surah.recitation)[surah.surah - 1]
        val stored = withContext(io) { files.stored(surah, verseCount(surah)) }
        return Request(size, stored.bytes, stored.missing, stored.now)
    }

    private suspend fun verseCount(surah: SurahRecitation) =
        quran.surahs().first { it.number == surah.surah }.verseCount

    private suspend fun next(): SurahRecitation? {
        if (work.value.full) return null
        return requests.value.orEmpty()
            .filterNot { (surah, request) -> request.saved || surah in work.value.failed }
            .keys.firstOrNull { allowed(it).first() }
    }

    private suspend fun saveWhileAllowed(surah: SurahRecitation) {
        work.update { it.copy(active = surah) }
        try {
            allowed(surah).transformLatest { allowed ->
                if (allowed) save(surah)
                emit(Unit)
            }.first()
        } catch (_: OutOfSpaceException) {
            work.update { it.copy(full = true) }
        } catch (_: IOException) {
            work.update { it.copy(failed = it.failed + surah) }
        } finally {
            withContext(NonCancellable) { recount(surah) }
            work.update { it.copy(active = null) }
        }
    }

    private suspend fun recount(surah: SurahRecitation) {
        val stored = read(surah)
        requests.update { all -> if (all != null && surah in all) all + (surah to stored) else all }
    }

    private fun allowed(surah: SurahRecitation): Flow<Boolean> =
        combine(network.connection, settings.downloadsOnMobileData, requests) { connection, onMobileData, requests ->
            val request = requests?.get(surah)
            request != null && request.allowedOn(connection, onMobileData)
        }.distinctUntilChanged()

    private suspend fun save(surah: SurahRecitation) = withContext(io) {
        val left = requests.value?.get(surah)?.run { size - bytes } ?: return@withContext
        if (files.freeSpace < left + SPARE_BYTES) throw OutOfSpaceException()
        val places = Semaphore(PARALLEL_FILES)
        files.missing(surah, verseCount(surah)).forEach { verse ->
            launch {
                val bytes = places.withPermit { fetcher.fetch(verse.address, verse.file) }
                count(surah, bytes.takeUnless { verse.basmala } ?: 0L)
            }
        }
    }

    private fun count(surah: SurahRecitation, bytes: Long) = requests.update { all ->
        val request = all?.get(surah) ?: return@update all
        all + (surah to request.copy(bytes = request.bytes + bytes, missing = request.missing - 1))
    }

    private fun statusOf(
        surah: SurahRecitation,
        request: Request,
        work: Work,
        connection: Connection,
        onMobileData: Boolean,
    ) = when {
        request.saved -> DownloadStatus.Saved
        work.full -> DownloadStatus.NoSpace
        connection == Connection.Offline -> DownloadStatus.WaitingForInternet
        !request.allowedOn(connection, onMobileData) -> DownloadStatus.WaitingForWifi
        work.active == surah -> DownloadStatus.Downloading
        surah in work.failed -> DownloadStatus.Failed
        else -> DownloadStatus.Queued
    }

    private data class Request(val size: Long, val bytes: Long, val missing: Int, val now: Boolean) {
        val saved: Boolean get() = missing == 0

        fun allowedOn(connection: Connection, onMobileData: Boolean) = when (connection) {
            Connection.Unlimited -> true
            Connection.MobileData -> onMobileData || now
            Connection.Offline -> false
        }
    }

    private data class Work(
        val running: Boolean = false,
        val active: SurahRecitation? = null,
        val failed: Set<SurahRecitation> = emptySet(),
        val full: Boolean = false,
    )

    private class OutOfSpaceException : IOException()

    private companion object {
        const val PARALLEL_FILES = 4
        const val SPARE_BYTES = 50_000_000L
    }
}
