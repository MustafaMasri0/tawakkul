package com.tawakkul.core.datastore

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey

internal object ForgetHiddenProblems : DataMigration<Preferences> {
    private val HIDDEN_PROBLEMS = stringSetPreferencesKey("hidden_problems")

    override suspend fun shouldMigrate(currentData: Preferences) = HIDDEN_PROBLEMS in currentData

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { remove(HIDDEN_PROBLEMS) }

    override suspend fun cleanUp() = Unit
}
