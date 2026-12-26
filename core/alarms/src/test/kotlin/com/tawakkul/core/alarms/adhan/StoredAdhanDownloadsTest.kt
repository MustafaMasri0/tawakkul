package com.tawakkul.core.alarms.adhan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoredAdhanDownloadsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val everyAdhan = AlertSettings(
        prayers = Prayer.entries.associateWith { PrayerAlerts(PrayerSound.Adhan) },
    )
    private val settings = FakeAlertSettingsRepository(everyAdhan)
    private val asked = mutableListOf<String>()
    private val schedules = mutableListOf<Schedule>()
    private val listening = FakeListeningSettingsRepository()
    private val network = FakeNetworkMonitor()
    private var sizeOf: (String) -> Long = { address ->
        AdhanRecording.entries.first { address in it.addresses }.bytes
    }

    @Test
    fun savesTheVoicesThatWillPlay() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()

        assertTrue(downloads.run())

        assertEquals(setOf(AdhanRecording.Alafasy, AdhanRecording.AlafasyFajr), downloads.saved.first())
        assertEquals(emptyList<File>(), unfinished())
    }

    @Test
    fun aliMullaIsOneFileForAllFivePrayers() = runTest(UnconfinedTestDispatcher()) {
        settings.settings.value = everyAdhan.copy(muezzin = Muezzin.AliMulla, fajrMuezzin = Muezzin.AliMulla)
        val downloads = downloads()

        assertTrue(downloads.run())

        assertEquals(1, asked.size)
        assertEquals(setOf(AdhanRecording.AliMulla, AdhanRecording.AliMullaFajr), downloads.saved.first())
    }

    @Test
    fun aDifferentFileIsNeverKept() = runTest(UnconfinedTestDispatcher()) {
        val rightSize = sizeOf
        sizeOf = { 512 }
        val downloads = downloads()
        assertFalse(downloads.run())
        assertEquals(emptySet<AdhanRecording>(), downloads.saved.first())
        assertEquals(emptyList<File>(), unfinished())

        sizeOf = rightSize
        assertTrue(downloads.run())
    }

    @Test
    fun onlyTheVoicesStillWantedKeepWhatWasHalfSaved() = runTest(UnconfinedTestDispatcher()) {
        val folder = File(context.filesDir, "adhan").apply { mkdirs() }
        val wanted = File(folder, "alafasy.mp3.download.1a.part").apply { writeText("half") }
        val dropped = File(folder, "ali-mulla.mp4.download.2b.part").apply { writeText("half") }
        sizeOf = { throw IOException("offline") }

        downloads().run()

        assertTrue(wanted.exists())
        assertFalse(dropped.exists())
    }

    @Test
    fun losingTheConnectionTriesAgainLater() = runTest(UnconfinedTestDispatcher()) {
        sizeOf = { throw IOException("offline") }

        assertFalse(downloads().run())
    }

    @Test
    fun aBlockedSiteIsReplacedByTheOther() = runTest(UnconfinedTestDispatcher()) {
        val rightSize = sizeOf
        sizeOf = { if ("islamweb" in it) throw IOException("blocked") else rightSize(it) }
        val downloads = downloads()

        assertTrue(downloads.run())

        assertEquals(setOf(AdhanRecording.Alafasy, AdhanRecording.AlafasyFajr), downloads.saved.first())
        assertEquals(emptySet<AdhanRecording>(), downloads.failed.first())
    }

    @Test
    fun oneVoiceFailingDoesNotHoldBackTheOther() = runTest(UnconfinedTestDispatcher()) {
        settings.settings.value = everyAdhan.copy(fajrMuezzin = Muezzin.AliMulla)
        val rightSize = sizeOf
        sizeOf = { if ("FajrAzan" in it) throw IOException("down") else rightSize(it) }
        val downloads = downloads()

        assertFalse(downloads.run())
        assertEquals(setOf(AdhanRecording.Alafasy), downloads.saved.first())
        assertTrue(AdhanRecording.AliMullaFajr in downloads.failed.first())

        sizeOf = rightSize
        assertTrue(downloads.run())
        assertEquals(emptySet<AdhanRecording>(), downloads.failed.first())
    }

    @Test
    fun anotherVoiceDoesNotWaitForTheFailedOne() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()
        backgroundScope.launch { downloads.keepReady() }
        sizeOf = { throw IOException("down") }
        downloads.run()

        settings.settings.value = everyAdhan.copy(muezzin = Muezzin.AliMulla)

        assertEquals(Schedule(needsWifi = false, restart = true), schedules.last())
        assertEquals(2, schedules.size)
    }

    @Test
    fun onlyMissingVoicesAskForADownload() = runTest(UnconfinedTestDispatcher()) {
        settings.settings.value = AlertSettings(prayers = mapOf(Prayer.Asr to PrayerAlerts(PrayerSound.Silent)))
        val downloads = downloads()
        backgroundScope.launch { downloads.keepReady() }
        assertEquals(emptyList<Schedule>(), schedules)

        settings.settings.value = everyAdhan
        settings.settings.value = everyAdhan.copy(volume = 0.5f)
        assertEquals(listOf(Schedule(needsWifi = false, restart = true)), schedules)

        downloads.run()
        settings.settings.value = everyAdhan.copy(volume = 0.7f)
        assertEquals(1, schedules.size)
    }

    @Test
    fun voicesWaitForWifiUntilMobileDataIsAllowed() = runTest(UnconfinedTestDispatcher()) {
        network.connection.value = Connection.MobileData
        backgroundScope.launch { downloads().keepReady() }
        settings.settings.value = everyAdhan.copy(muezzin = Muezzin.AliMulla)

        listening.setDownloadsOnMobileData(true)

        assertEquals(
            listOf(
                Schedule(needsWifi = true, restart = true),
                Schedule(needsWifi = true, restart = false),
                Schedule(needsWifi = false, restart = true),
            ),
            schedules,
        )
    }

    private data class Schedule(val needsWifi: Boolean, val restart: Boolean)

    private fun TestScope.downloads() = StoredAdhanDownloads(
        files = AdhanFiles(context),
        fetcher = { address, file, _ ->
            asked += address
            file.writeText("adhan")
            sizeOf(address)
        },
        scheduler = { needsWifi, restart -> schedules += Schedule(needsWifi, restart) },
        settings = settings,
        listening = listening,
        network = network,
        io = UnconfinedTestDispatcher(testScheduler),
    )

    private fun unfinished() =
        File(context.filesDir, "adhan").listFiles().orEmpty().filter { it.name.endsWith(".download") }
}
