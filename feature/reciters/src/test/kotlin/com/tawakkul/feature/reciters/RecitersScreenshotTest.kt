package com.tawakkul.feature.reciters

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class RecitersScreenshotTest(private val language: String, private val mode: ReadingMode) {
    @Test
    fun reciters() = capture("list") {
        val rows = Recitation.entries.map {
            ReciterRow(
                recitation = it,
                savedSurahs = if (it == Recitation.Husary) 12 else 0,
                chosen = it == Recitation.Alafasy,
                sampling = it == Recitation.AbdulBasit,
            )
        }
        RecitersScreen(RecitersUiState.Ready(rows), onBack = {}, onChoose = {}, onToggleSample = {})
    }

    @Test
    fun downloads() = capture("downloads") {
        DownloadsScreen(
            state = DownloadsUiState.Ready(
                chosen = Recitation.Alafasy,
                wordHighlight = true,
                onMobileData = false,
                reciters = Recitation.entries.map {
                    if (it == Recitation.Husary) SavedRecitation(it, 12, 312_000_000L) else SavedRecitation(it)
                },
            ),
            onBack = {},
            onChangeReciter = {},
            onOpen = {},
            onWordHighlightChange = {},
            onMobileDataChange = {},
        )
    }

    @Test
    fun surahsBeforeDownloading() = captureSurahs("surahs", emptyList())

    @Test
    fun surahsDownloading() = captureSurahs(
        "surahs_downloading",
        listOf(DownloadStatus.Saved, DownloadStatus.Downloading, DownloadStatus.Queued, DownloadStatus.Failed),
    )

    @Test
    fun surahsWaitingForWifi() =
        captureSurahs("surahs_waiting", listOf(DownloadStatus.Saved, DownloadStatus.WaitingForWifi))

    @Test
    fun deleting() = capture("delete") {
        DeleteDialog("${surahs[1].surah.nameEnglish}?", bytes = 12_300_000L, onDelete = {}, onDismiss = {})
    }

    private fun captureSurahs(name: String, statuses: List<DownloadStatus>) = capture(name) {
        val rows = surahs.zip(statuses + List(surahs.size - statuses.size) { null }) { row, status ->
            row.copy(download = status?.let { SurahDownload(row.size / if (it.isSaved) 1 else 3, row.size, it) })
        }
        SurahDownloadsScreen(SurahDownloadsUiState.Ready(Recitation.Husary, rows), SurahDownloadsActions())
    }

    private val DownloadStatus.isSaved get() = this == DownloadStatus.Saved

    private fun capture(name: String, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        captureRoboImage("build/outputs/roborazzi/reciters_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode, content = content)
            }
        }
    }

    private companion object {
        val surahs = listOf(
            Triple("Al-Fatihah", "الفاتحة", 1_100_000L),
            Triple("Al-Baqarah", "البقرة", 172_000_000L),
            Triple("Ali 'Imran", "آل عمران", 102_000_000L),
            Triple("An-Nisa", "النساء", 104_000_000L),
            Triple("Al-Ma'idah", "المائدة", 81_000_000L),
            Triple("Al-An'am", "الأنعام", 84_000_000L),
            Triple("Al-A'raf", "الأعراف", 1_240_000_000L),
        ).mapIndexed { index, (name, arabic, size) ->
            SurahRow(Surah(index + 1, arabic, name, name, 7, Revelation.Meccan, 1), size)
        }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
