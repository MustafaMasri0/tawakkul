package com.tawakkul.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.tawakkul.core.datastore.ReadingSettingsDataSource
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineReadingSettingsRepositoryTest {
    private val full = object : DataStore<Preferences> {
        override val data = flowOf(emptyPreferences())

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences) =
            throw IOException("No space left on device")
    }

    @Test
    fun aFullPhoneKeepsTheSettingsItHadAndDoesNotFail() = runTest {
        val repository = OfflineReadingSettingsRepository(ReadingSettingsDataSource(full))

        repository.setView(ReadingView.Flowing)
        repository.setTextSize(40)
        repository.setLineSpacing(LineSpacing.Relaxed)
        repository.setPageNumbers(false)
        repository.setPageColour(PageColour.Sepia)
        repository.setKeepScreenOn(false)
        repository.setVolumeKeysTurnPages(true)

        assertEquals(ReadingSettings(), repository.settings.first())
    }
}
