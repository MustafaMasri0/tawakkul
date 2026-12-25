package com.tawakkul.feature.reciters

import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val settings = FakeListeningSettingsRepository()
    private val downloads = FakeRecitationDownloads()
    private val overview by lazy { DownloadsViewModel(ReciterChoice(settings), downloads, settings) }
    private val surahs by lazy {
        SurahDownloadsViewModel(
            recitation = Recitation.Husary,
            downloads = downloads,
            sizes = { List(SURAHS) { SIZE } },
            quran = FakeQuranRepository(
                surahs = (1..SURAHS).map { Surah(it, "", "", "", 7, Revelation.Meccan, 1) },
            ),
        )
    }

    @Test
    fun countsTheSpaceUsed() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { overview.uiState.collect {} }
        downloads.save(Recitation.Husary, 1, 2)
        downloads.save(Recitation.Minshawi, 3)

        val state = overview.uiState.value as DownloadsUiState.Ready
        assertEquals(3 * SIZE, state.bytes)
        assertEquals(2, state.reciters.single { it.recitation == Recitation.Husary }.savedSurahs)
    }

    @Test
    fun mobileDataIsOffUntilAllowed() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { overview.uiState.collect {} }
        assertFalse((overview.uiState.value as DownloadsUiState.Ready).onMobileData)

        overview.onMobileDataChange(true)

        assertTrue((overview.uiState.value as DownloadsUiState.Ready).onMobileData)
    }

    @Test
    fun wordsAreHighlightedUntilTurnedOff() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { overview.uiState.collect {} }
        assertTrue((overview.uiState.value as DownloadsUiState.Ready).wordHighlight)

        overview.onWordHighlightChange(false)

        assertFalse((overview.uiState.value as DownloadsUiState.Ready).wordHighlight)
    }

    @Test
    fun showsTheSizeOfTheWholeQuranFirst() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { surahs.uiState.collect {} }

        assertEquals(SURAHS * SIZE, ready.size)
        assertTrue(ready.surahs.all { it.download == null })
    }

    @Test
    fun downloadsTheRest() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { surahs.uiState.collect {} }
        downloads.save(Recitation.Husary, 1, 2)

        surahs.onDownloadAll()

        assertEquals(listOf(1, 2), ready.saved.map { it.surah.number })
        assertEquals(SURAHS - 2, ready.pending.size)
        assertTrue(ready.requestedAll)
    }

    @Test
    fun tryingAgainAsksOnlyForWhatFailed() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { surahs.uiState.collect {} }
        downloads.set(Recitation.Husary, 5, DownloadStatus.Failed)

        surahs.onRetry()

        assertEquals(listOf(5), ready.pending.map { it.surah.number })
        assertEquals(DownloadStatus.WaitingForWifi, ready.pending.single().download?.status)
    }

    @Test
    fun cancellingKeepsWhatIsSaved() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { surahs.uiState.collect {} }
        downloads.save(Recitation.Husary, 1)
        surahs.onDownload(2)
        surahs.onDownloadNow()
        assertEquals(DownloadStatus.Downloading, ready.pending.single().download?.status)

        surahs.onCancelAll()
        assertEquals(listOf(1), ready.surahs.filter { it.download != null }.map { it.surah.number })

        surahs.onDeleteAll()
        assertTrue(ready.surahs.all { it.download == null })
    }

    @Test
    fun deletingLeavesOtherRecitersAlone() = runTest(mainDispatcher.dispatcher) {
        backgroundScope.launch { surahs.uiState.collect {} }
        downloads.save(Recitation.Husary, 1, 2)
        downloads.save(Recitation.Alafasy, 1)

        surahs.onRemove(1)

        assertEquals(listOf(2), ready.saved.map { it.surah.number })
        assertTrue(downloads.downloads.value.isSaved(Recitation.Alafasy, 1))
    }

    private val ready get() = surahs.uiState.value as SurahDownloadsUiState.Ready

    private companion object {
        const val SIZE = FakeRecitationDownloads.SIZE
    }
}
