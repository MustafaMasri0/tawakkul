package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReadingSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun startsWithTheDefaults() = runTest {
        assertEquals(ReadingSettings(), dataSource().settings.first())
    }

    @Test
    fun keepsEachSettingItWasGiven() = runTest {
        val dataSource = dataSource()

        dataSource.setView(ReadingView.Flowing)
        dataSource.setTextSize(40)
        dataSource.setLineSpacing(LineSpacing.Relaxed)
        dataSource.setPageNumbers(false)
        dataSource.setPageColour(PageColour.Sepia)
        dataSource.setKeepScreenOn(false)
        dataSource.setVolumeKeysTurnPages(true)

        assertEquals(
            ReadingSettings(
                view = ReadingView.Flowing,
                pageColour = PageColour.Sepia,
                textSize = 40,
                lineSpacing = LineSpacing.Relaxed,
                pageNumbers = false,
                keepScreenOn = false,
                volumeKeysTurnPages = true,
            ),
            dataSource.settings.first(),
        )
    }

    @Test
    fun aDamagedFileFallsBackToTheDefaults() = runTest {
        val dataSource = dataSource { it.writeBytes(byteArrayOf(1, 2, 3)) }

        assertEquals(ReadingSettings(), dataSource.settings.first())
    }

    private fun TestScope.dataSource(prepare: (File) -> Unit = { it.delete() }) = ReadingSettingsDataSource(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.newFile("settings.preferences_pb").also(prepare)
        },
    )
}
