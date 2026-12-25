package com.tawakkul.core.audio.download

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.FakeAudioHost.Companion.FILE_BYTES
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeQuranRepository
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoredRecitationDownloadsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val host = FakeAudioHost()
    private val network = FakeNetworkMonitor()
    private val settings = FakeListeningSettingsRepository()
    private val schedules = mutableListOf<Boolean>()
    private var surahSize = VERSES * FILE_BYTES.toLong()

    @Test
    fun savesEveryVerseAndTheBasmala() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH))
        assertEquals(DownloadStatus.Queued, downloads.surah()?.status)
        assertEquals(listOf(false), schedules)
        assertTrue(downloads.run())

        assertEquals(SurahDownload(surahSize, surahSize, DownloadStatus.Saved), downloads.surah())
        assertEquals(setOf("001001", "112001", "112002", "112003", "112004"), host.asked.toSet())
    }

    @Test
    fun picksUpWhereItStopped() = runTest(UnconfinedTestDispatcher()) {
        host.missing = setOf("112004")
        val interrupted = downloads()
        interrupted.download(RECITER, listOf(SURAH))
        assertFalse(interrupted.run())
        assertEquals(DownloadStatus.Failed, interrupted.surah()?.status)
        host.missing = emptySet()
        host.asked.clear()

        val restarted = downloads()
        assertEquals(DownloadStatus.Queued, restarted.surah()?.status)
        assertTrue(restarted.run())

        assertEquals(DownloadStatus.Saved, restarted.surah()?.status)
        assertTrue("112004" in host.asked)
        assertTrue(host.asked.size < VERSES)
    }

    @Test
    fun aCutOffFileIsNeverKept() = runTest(UnconfinedTestDispatcher()) {
        host.cutOff = setOf("112002")
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH))
        assertFalse(downloads.run())

        assertEquals(DownloadStatus.Failed, downloads.surah()?.status)
        assertFalse(folder().list().orEmpty().any { it.startsWith("002") })
    }

    @Test
    fun oneFailureDoesNotStopTheOtherSurahs() = runTest(UnconfinedTestDispatcher()) {
        host.missing = setOf("112001")
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH, OTHER_SURAH))
        assertFalse(downloads.run())

        assertEquals(DownloadStatus.Failed, downloads.surah()?.status)
        assertEquals(DownloadStatus.Saved, downloads.surah(OTHER_SURAH)?.status)
    }

    @Test
    fun waitsForWifi() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH))
        downloads.run()

        assertEquals(DownloadStatus.WaitingForWifi, downloads.surah()?.status)
        assertEquals(emptyList<String>(), host.asked)
        assertTrue(schedules.all { needsWifi -> needsWifi })
    }

    @Test
    fun downloadNowUsesMobileDataForThatSurahOnly() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        val downloads = downloads()
        downloads.download(RECITER, listOf(SURAH, OTHER_SURAH))

        downloads.downloadNow(RECITER, listOf(SURAH))
        assertFalse(schedules.last())
        downloads.run()

        assertEquals(DownloadStatus.Saved, downloads.surah()?.status)
        assertEquals(DownloadStatus.WaitingForWifi, downloads.surah(OTHER_SURAH)?.status)
        assertTrue(schedules.last())
    }

    @Test
    fun downloadNowIsRememberedAfterARestart() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        downloads().downloadNow(RECITER, listOf(SURAH))

        assertEquals(DownloadStatus.Queued, downloads().surah()?.status)
    }

    @Test
    fun theSettingAllowsMobileData() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        val downloads = downloads()
        downloads.download(RECITER, listOf(SURAH))
        assertTrue(schedules.last())

        settings.setDownloadsOnMobileData(true)
        assertFalse(schedules.last())
        downloads.run()

        assertEquals(DownloadStatus.Saved, downloads.surah()?.status)
    }

    @Test
    fun losingWifiHalfwayStopsAndKeepsWhatIsSaved() = runTest(UnconfinedTestDispatcher()) {
        host.onAsked = { if (it == "112003") network.connection.value = Connection.MobileData }
        val downloads = downloads(io = StandardTestDispatcher(testScheduler))
        downloads.download(RECITER, listOf(SURAH))
        runCurrent()

        assertTrue(downloads.run())
        assertEquals(DownloadStatus.WaitingForWifi, downloads.surah()?.status)
        assertTrue(schedules.last())
        assertFalse("112004" in host.asked)

        host.onAsked = {}
        network.connection.value = Connection.Unlimited
        downloads.run()

        assertEquals(SurahDownload(surahSize, surahSize, DownloadStatus.Saved), downloads.surah())
    }

    @Test
    fun saysWhenThereIsNoInternet() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.Offline
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH))

        assertEquals(DownloadStatus.WaitingForInternet, downloads.surah()?.status)
    }

    @Test
    fun stopsWhenThePhoneIsFull() = runTest(UnconfinedTestDispatcher()) {
        surahSize = Long.MAX_VALUE / 2
        val downloads = downloads()

        downloads.download(RECITER, listOf(SURAH, OTHER_SURAH))
        downloads.run()

        assertEquals(DownloadStatus.NoSpace, downloads.surah()?.status)
        assertEquals(emptyList<String>(), host.asked)
    }

    @Test
    fun saysThereIsNoSpaceWhenNothingCanBeWritten() = runTest(UnconfinedTestDispatcher()) {
        File(context.filesDir, "recitations").createNewFile()
        val downloads = downloads()

        downloads.downloadNow(RECITER, listOf(SURAH))

        assertEquals(DownloadStatus.NoSpace, downloads.surah()?.status)
        assertEquals(emptyList<Boolean>(), schedules)
    }

    @Test
    fun aRunWithNothingToDoIsNotScheduledAgain() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        val downloads = downloads()
        downloads.download(RECITER, listOf(SURAH))
        schedules.clear()

        assertFalse(downloads.run())

        assertEquals(emptyList<Boolean>(), schedules)
    }

    @Test
    fun cancellingHalfwayDeletesTheFiles() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()
        host.onAsked = { if (it == "112003") downloads.remove(RECITER, listOf(SURAH)) }
        downloads.download(RECITER, listOf(SURAH))

        assertTrue(downloads.run())

        assertNull(downloads.surah())
        assertFalse(folder().exists())
    }

    @Test
    fun deletingTheLastSurahDeletesTheBasmalaToo() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()
        downloads.download(RECITER, listOf(SURAH, OTHER_SURAH))
        downloads.run()

        downloads.remove(RECITER, listOf(SURAH))
        assertTrue(File(folder().parentFile, "basmala.mp3").exists())

        downloads.remove(RECITER, listOf(OTHER_SURAH))
        assertFalse(checkNotNull(folder().parentFile).exists())
    }

    private suspend fun StoredRecitationDownloads.surah(number: Int = SURAH) = downloads.first()[RECITER, number]

    private fun folder() = File(context.filesDir, "recitations/${RECITER.folder}/$SURAH")

    private fun TestScope.downloads(
        io: CoroutineDispatcher = UnconfinedTestDispatcher(testScheduler),
    ): StoredRecitationDownloads = StoredRecitationDownloads(
        files = RecitationFiles(context),
        sizes = { List(114) { surahSize } },
        fetcher = AudioFetcher(host),
        scheduler = { schedules += it },
        quran = FakeQuranRepository(
            surahs = listOf(SURAH, OTHER_SURAH).map { Surah(it, "", "", "", VERSES, Revelation.Meccan, 1) },
        ),
        network = network,
        settings = settings,
        scope = backgroundScope,
        io = io,
    )

    private companion object {
        val RECITER = Recitation.Alafasy
        const val SURAH = 112
        const val OTHER_SURAH = 113
        const val VERSES = 4
    }
}
