package com.tawakkul.core.data

import android.database.sqlite.SQLiteException
import android.util.Log
import java.io.IOException

internal suspend fun saveIfPossible(tag: String, save: suspend () -> Unit) {
    savedIfPossible(tag, save)
}

internal suspend fun savedIfPossible(tag: String, save: suspend () -> Unit): Boolean = try {
    save()
    true
} catch (error: SQLiteException) {
    Log.w(tag, NOT_SAVED, error)
    false
} catch (error: IOException) {
    Log.w(tag, NOT_SAVED, error)
    false
}

private const val NOT_SAVED = "Change not saved"
