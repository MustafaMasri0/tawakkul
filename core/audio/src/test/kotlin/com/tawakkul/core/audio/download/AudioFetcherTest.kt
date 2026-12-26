package com.tawakkul.core.audio.download

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AudioFetcherTest {
    private val folder = File(ApplicationProvider.getApplicationContext<Context>().filesDir, "fetched")
    private val file = File(folder, "adhan.mp3")
    private val host = DroppingHost()
    private val fetcher = AudioFetcher(host)

    @Test
    fun aDroppedConnectionGoesOnFromWhatWasSaved() = runTest {
        host.dropAfter = DROP_AT

        assertCutOff { fetch(FIRST) }
        host.dropAfter = null
        assertEquals(BYTES.toLong(), fetch(FIRST))

        assertEquals(listOf(FIRST to 0L, FIRST to DROP_AT.toLong()), host.opened)
        assertArrayEquals(host.content(FIRST), file.readBytes())
        assertEquals(listOf(file.name), folder.list().orEmpty().toList())
    }

    @Test
    fun anotherAddressNeverGoesOnFromThisOne() = runTest {
        host.dropAfter = DROP_AT
        assertCutOff { fetch(FIRST) }
        host.dropAfter = null

        fetch(SECOND)

        assertEquals(SECOND to 0L, host.opened.last())
        assertArrayEquals(host.content(SECOND), file.readBytes())
        assertEquals(listOf(file.name), folder.list().orEmpty().toList())
    }

    @Test
    fun aDifferentFileIsNotKeptForNextTime() = runTest {
        host.dropAfter = DROP_AT
        assertCutOff { fetch(FIRST) }
        host.dropAfter = null

        assertCutOff { fetch(FIRST, expected = BYTES + 1L) }
        assertFalse(file.exists())

        fetch(FIRST)
        assertEquals(FIRST to 0L, host.opened.last())
    }

    private suspend fun assertCutOff(fetch: suspend () -> Long) {
        assertTrue(runCatching { fetch() }.exceptionOrNull() is IOException)
    }

    private suspend fun fetch(address: String, expected: Long = BYTES.toLong()): Long {
        folder.mkdirs()
        return fetcher.fetch(address, file, expected)
    }

    private class DroppingHost : DataSource.Factory {
        val opened = mutableListOf<Pair<String, Long>>()
        var dropAfter: Int? = null

        fun content(address: String) = ByteArray(BYTES) { (it * address.length % 251).toByte() }

        override fun createDataSource(): DataSource = Source()

        private inner class Source : BaseDataSource(true) {
            private var uri: Uri? = null
            private var bytes = ByteArray(0)
            private var at = 0
            private var sent = 0

            override fun open(dataSpec: DataSpec): Long {
                val address = dataSpec.uri.toString()
                opened += address to dataSpec.position
                uri = dataSpec.uri
                bytes = content(address)
                at = dataSpec.position.toInt()
                sent = 0
                return (BYTES - at).toLong()
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (at == BYTES) return C.RESULT_END_OF_INPUT
                val drop = dropAfter
                if (drop != null && sent >= drop) throw IOException("connection lost")
                val count = minOf(length, BYTES - at, drop?.minus(sent) ?: Int.MAX_VALUE)
                bytes.copyInto(buffer, offset, at, at + count)
                at += count
                sent += count
                return count
            }

            override fun getUri(): Uri? = uri

            override fun close() {
                uri = null
            }
        }
    }

    private companion object {
        const val BYTES = 50_000
        const val DROP_AT = 20_000
        const val FIRST = "https://archive.org/download/adhan/ali-mulla.mp3"
        const val SECOND = "https://cdn.example/adhan-copy.mp3"
    }
}
