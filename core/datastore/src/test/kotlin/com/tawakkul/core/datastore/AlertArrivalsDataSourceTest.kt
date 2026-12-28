package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.AlertArrivals
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import java.time.Instant
import kotlinx.coroutines.flow.first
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
class AlertArrivalsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun remembersWhatIsExpectedAndWhatWasMissed() = runTest {
        val dataSource = AlertArrivalsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("alert_arrivals.preferences_pb").also { it.delete() }
            },
        )
        val fajr = ExpectedAlert("Adhan", Prayer.Fajr, Instant.ofEpochSecond(100))
        val asr = ExpectedAlert("Reminder", Prayer.Asr, Instant.ofEpochSecond(200))
        assertEquals(AlertArrivals(), dataSource.arrivals.first())

        dataSource.update { AlertArrivals(expected = setOf(fajr, asr), missed = setOf(fajr)) }
        assertEquals(AlertArrivals(expected = setOf(fajr, asr), missed = setOf(fajr)), dataSource.arrivals.first())

        dataSource.update { it.arrived(asr) }
        assertEquals(AlertArrivals(expected = setOf(fajr), missed = setOf(fajr)), dataSource.arrivals.first())
    }
}
