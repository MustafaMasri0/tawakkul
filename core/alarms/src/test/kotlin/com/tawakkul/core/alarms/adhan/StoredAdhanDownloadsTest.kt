package com.tawakkul.core.alarms.adhan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
    private var schedules = 0
    private var sizeOf: (String) -> Long = { address ->
        AdhanRecording.entries.first { it.address == address }.bytes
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
    fun losingTheConnectionTriesAgainLater() = runTest(UnconfinedTestDispatcher()) {
        sizeOf = { throw IOException("offline") }

        assertFalse(downloads().run())
    }

    @Test
    fun onlyMissingVoicesAskForADownload() = runTest(UnconfinedTestDispatcher()) {
        val downloads = downloads()
        downloads.keepReady(AlertSettings(prayers = mapOf(Prayer.Asr to PrayerAlerts(PrayerSound.Silent))))
        assertEquals(0, schedules)

        downloads.keepReady(everyAdhan)
        assertEquals(1, schedules)

        downloads.run()
        downloads.keepReady(everyAdhan)
        assertEquals(1, schedules)
    }

    private fun TestScope.downloads() = StoredAdhanDownloads(
        files = AdhanFiles(context),
        fetcher = { address, file ->
            asked += address
            file.writeText("adhan")
            sizeOf(address)
        },
        scheduler = { schedules++ },
        settings = settings,
        io = UnconfinedTestDispatcher(testScheduler),
    )

    private fun unfinished() =
        File(context.filesDir, "adhan").listFiles().orEmpty().filter { it.name.endsWith(".download") }
}
