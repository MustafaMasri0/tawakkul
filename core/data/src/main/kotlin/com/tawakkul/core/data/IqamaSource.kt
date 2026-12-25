package com.tawakkul.core.data

import com.tawakkul.core.database.di.IoDispatcher
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

internal fun interface IqamaSource {
    suspend fun fetch(): String
}

internal class GitHubIqamaSource @Inject constructor(@param:IoDispatcher private val dispatcher: CoroutineDispatcher) :
    IqamaSource {
    override suspend fun fetch(): String = withContext(dispatcher) {
        val connection = URL(ADDRESS).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Answered ${connection.responseCode}")
            }
            connection.inputStream.bufferedReader().use { reader ->
                val text = CharArray(MAX_CHARACTERS + 1)
                var length = 0
                while (length < text.size) {
                    val read = reader.read(text, length, text.size - length)
                    if (read < 0) break
                    length += read
                }
                if (length > MAX_CHARACTERS) throw IOException("Longer than $MAX_CHARACTERS characters")
                String(text, 0, length)
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val ADDRESS = "https://raw.githubusercontent.com/MustafaMasri0/tawakkul/main/data/iqama.json"
        const val TIMEOUT_MILLIS = 15_000
        const val MAX_CHARACTERS = 200_000
    }
}
