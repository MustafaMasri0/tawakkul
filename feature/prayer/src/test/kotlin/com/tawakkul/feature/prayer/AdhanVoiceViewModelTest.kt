package com.tawakkul.feature.prayer

import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.FakeAdhanDownloads
import com.tawakkul.core.testing.FakeAdhanSampler
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AdhanVoiceViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = FakeAlertSettingsRepository()
    private val sampler = FakeAdhanSampler()
    private val downloads = FakeAdhanDownloads(setOf(AdhanRecording.Alafasy))
    private val network = FakeNetworkMonitor()

    @Test
    fun fajrAndTheOtherPrayersAreChosenApart() = runTest(main.dispatcher) {
        viewModel(Prayer.Fajr).onChoose(Muezzin.AliMulla)
        assertEquals(Muezzin.AliMulla, settings.settings.value.fajrMuezzin)
        assertEquals(Muezzin.Alafasy, settings.settings.value.muezzin)

        val others = viewModel(Prayer.Asr)
        assertEquals(listOf(Muezzin.Alafasy), others.ready.voices.filter { it.isChosen }.map { it.muezzin })
        others.onChoose(Muezzin.AliMulla)
        assertEquals(Muezzin.AliMulla, settings.settings.value.muezzin)
    }

    @Test
    fun showsWhichVoicesAreSavedAndCanBeHeard() = runTest(main.dispatcher) {
        network.connection.value = Connection.Offline

        val (alafasy, aliMulla) = viewModel(Prayer.Isha).ready.voices

        assertEquals(true to true, alafasy.isSaved to alafasy.canSample)
        assertEquals(false to false, aliMulla.isSaved to aliMulla.canSample)
    }

    @Test
    fun theVolumeIsHeardInTheSampleAndKept() = runTest(main.dispatcher) {
        val viewModel = viewModel(Prayer.Isha)
        viewModel.onToggleSample(Muezzin.AliMulla)
        assertEquals(AdhanRecording.AliMulla, sampler.playing.value)

        viewModel.onVolumeChange(0.4f)
        assertEquals(0.4f, sampler.volume)
        assertEquals(0.4f, viewModel.ready.volume)

        viewModel.onHidden()
        assertNull(sampler.playing.value)
    }

    private val AdhanVoiceViewModel.ready get() = uiState.value as AdhanVoiceUiState.Ready

    private fun TestScope.viewModel(prayer: Prayer) =
        AdhanVoiceViewModel(prayer, settings, sampler, downloads, network).also {
            backgroundScope.launch { it.uiState.collect {} }
        }
}
