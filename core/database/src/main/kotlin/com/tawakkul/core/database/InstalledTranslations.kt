package com.tawakkul.core.database

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.TranslationDao
import com.tawakkul.core.database.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class InstalledTranslations @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private val lock = Mutex()
    private val resources by lazy(::installedResources)
    private val open = mutableMapOf<InstalledResource, TranslationDatabase>()

    suspend fun dao(language: String): TranslationDao? = lock.withLock {
        withContext(dispatcher) {
            val resource = resources.firstOrNull { it.language == language }
                ?: resources.first { it.language == FALLBACK_LANGUAGE }
            val database = open[resource] ?: open(resource)?.also { open[resource] = it }
            database?.translationDao()
        }
    }

    fun close() {
        open.values.forEach(TranslationDatabase::close)
        open.clear()
    }

    private fun open(resource: InstalledResource): TranslationDatabase? {
        val fileName = "${resource.id}-v${resource.version}.db"
        context.databaseList()
            .filter { it.startsWith("${resource.id}-v") && !it.startsWith(fileName) }
            .forEach(context::deleteDatabase)
        val file = context.getDatabasePath(fileName)
        if (!file.exists() && !install(resource, file)) return null
        return Room.databaseBuilder(context, TranslationDatabase::class.java, fileName)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
    }

    private fun install(resource: InstalledResource, file: File): Boolean {
        val partial = File(file.path + PARTIAL_SUFFIX)
        return try {
            file.parentFile?.mkdirs()
            context.assets.open("$DIRECTORY/${resource.file}").use { asset ->
                partial.outputStream().use { output ->
                    asset.copyTo(output)
                    output.fd.sync()
                }
            }
            partial.renameTo(file)
        } catch (error: IOException) {
            Log.w(TAG, "Could not install ${resource.id}", error)
            partial.delete()
            false
        }
    }

    private fun installedResources(): List<InstalledResource> {
        val json = context.assets.open("$DIRECTORY/installed.json").bufferedReader().use { it.readText() }
        val resources = JSONObject(json).getJSONArray("resources")
        return List(resources.length()) { index ->
            val resource = resources.getJSONObject(index)
            InstalledResource(
                id = resource.getString("id"),
                language = resource.getString("language"),
                version = resource.getInt("version"),
                file = resource.getString("file"),
            )
        }
    }

    private data class InstalledResource(val id: String, val language: String, val version: Int, val file: String)

    private companion object {
        const val DIRECTORY = "resources"
        const val PARTIAL_SUFFIX = ".partial"
        const val TAG = "InstalledTranslations"
        const val FALLBACK_LANGUAGE = "en"
    }
}
