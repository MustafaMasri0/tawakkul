package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListeningSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun remembersSpeedPauseAndWordHighlight() = runTest {
        val dataSource = ListeningSettingsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("settings.preferences_pb").also { it.delete() }
            },
        )
        assertEquals(PlaybackSpeed.NORMAL, dataSource.playbackSpeed.first())
        assertEquals(VersePause.None, dataSource.versePause.first())
        assertTrue(dataSource.wordHighlight.first())

        dataSource.setPlaybackSpeed(1.25f)
        dataSource.setVersePause(VersePause.VerseLength)
        dataSource.setWordHighlight(false)

        assertEquals(1.25f, dataSource.playbackSpeed.first())
        assertEquals(VersePause.VerseLength, dataSource.versePause.first())
        assertFalse(dataSource.wordHighlight.first())
    }
}
