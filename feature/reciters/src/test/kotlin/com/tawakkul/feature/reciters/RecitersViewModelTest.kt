package com.tawakkul.feature.reciters

import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeRecitationSampler
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecitersViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val settings = FakeListeningSettingsRepository()
    private val downloads = FakeRecitationDownloads()
    private val network = FakeNetworkMonitor()
    private val sampler = FakeRecitationSampler()
    private val viewModel by lazy { RecitersViewModel(ReciterChoice(settings), downloads, network, sampler) }

    @Test
    fun startsWithAlafasyAndRemembersTheChoice() = watching {
        assertEquals(Recitation.Alafasy, chosen)
        sampler.play(Recitation.Husary)

        viewModel.onChoose(Recitation.Husary)

        assertEquals(Recitation.Husary, chosen)
        assertEquals("Husary", settings.reciter.value)
        assertNull(sampler.playing.value)
    }

    @Test
    fun playsOneSampleAtATime() = watching {
        viewModel.onToggleSample(Recitation.Husary)
        viewModel.onToggleSample(Recitation.Minshawi)
        assertEquals(listOf(Recitation.Minshawi), rows.filter { it.sampling }.map { it.recitation })

        viewModel.onToggleSample(Recitation.Minshawi)
        assertTrue(rows.none { it.sampling })
    }

    @Test
    fun leavingStopsTheSample() = watching {
        viewModel.onToggleSample(Recitation.Husary)

        viewModel.onHidden()

        assertNull(sampler.playing.value)
    }

    @Test
    fun offlineOnlyDownloadedSamplesPlay() = watching {
        downloads.save(Recitation.Husary, 1)
        network.connection.value = Connection.Offline

        assertTrue(row(Recitation.Husary).canSample)
        assertFalse(row(Recitation.Alafasy).canSample)
    }

    @Test
    fun filtersByStyleAndDownloads() = watching {
        downloads.save(Recitation.Shuraim, 2, 3)

        fun shown(filter: ReciterFilter) = rows.filter(filter.accepts).map { it.recitation }
        assertEquals(Recitation.entries, shown(ReciterFilter.All))
        assertEquals(listOf(Recitation.AbdulBasitMujawwad), shown(ReciterFilter.Mujawwad))
        assertEquals(listOf(Recitation.HusaryTeaching), shown(ReciterFilter.Teaching))
        assertEquals(listOf(Recitation.Shuraim), shown(ReciterFilter.Downloaded))
        assertEquals(2, row(Recitation.Shuraim).savedSurahs)
    }

    private val rows get() = (viewModel.uiState.value as RecitersUiState.Ready).reciters
    private val chosen get() = rows.single { it.chosen }.recitation

    private fun row(recitation: Recitation) = rows.single { it.recitation == recitation }

    private fun watching(test: suspend TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        test()
    }
}
