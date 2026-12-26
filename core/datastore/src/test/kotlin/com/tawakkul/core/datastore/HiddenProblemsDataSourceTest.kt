package com.tawakkul.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.model.AlertProblem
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
class HiddenProblemsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun remembersTheProblemsPutAside() = runTest {
        val dataSource = HiddenProblemsDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                folder.newFile("hidden_problems.preferences_pb").also { it.delete() }
            },
        )
        assertEquals(emptySet<AlertProblem>(), dataSource.problems.first())

        dataSource.update { it + AlertProblem.Battery + AlertProblem.Clock }
        assertEquals(setOf(AlertProblem.Battery, AlertProblem.Clock), dataSource.problems.first())

        dataSource.update { it - AlertProblem.Battery }
        assertEquals(setOf(AlertProblem.Clock), dataSource.problems.first())
    }
}
