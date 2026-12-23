package com.tawakkul.core.data

import android.database.sqlite.SQLiteException
import android.util.Log
import java.io.IOException

internal suspend fun saveIfPossible(tag: String, save: suspend () -> Unit) {
    try {
        save()
    } catch (error: SQLiteException) {
        Log.w(tag, NOT_SAVED, error)
    } catch (error: IOException) {
        Log.w(tag, NOT_SAVED, error)
    }
}

private const val NOT_SAVED = "Change not saved"
