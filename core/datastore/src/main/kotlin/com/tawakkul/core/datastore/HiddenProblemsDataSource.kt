package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.tawakkul.core.datastore.di.HiddenProblemsStore
import com.tawakkul.core.model.AlertProblem
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class HiddenProblemsDataSource @Inject constructor(
    @param:HiddenProblemsStore private val dataStore: DataStore<Preferences>,
) {
    val problems: Flow<Set<AlertProblem>> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.problems() }

    suspend fun update(change: (Set<AlertProblem>) -> Set<AlertProblem>) {
        dataStore.edit { preferences ->
            preferences[PROBLEMS] = change(preferences.problems()).mapTo(mutableSetOf()) { it.name }
        }
    }

    private fun Preferences.problems() = this[PROBLEMS].orEmpty()
        .mapNotNullTo(mutableSetOf()) { name -> AlertProblem.entries.find { it.name == name } }

    private companion object {
        val PROBLEMS = stringSetPreferencesKey("hidden_problems")
    }
}
