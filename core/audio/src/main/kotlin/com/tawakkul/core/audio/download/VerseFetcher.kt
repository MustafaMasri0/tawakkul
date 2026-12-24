package com.tawakkul.core.audio.download

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.tawakkul.core.audio.di.RemoteAudio
import java.io.File
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@OptIn(UnstableApi::class)
internal class VerseFetcher @Inject constructor(@RemoteAudio private val audio: DataSource.Factory) {
    suspend fun fetch(verse: VerseFile): Long {
        val source = audio.createDataSource()
        val part = File("${verse.file.path}.part")
        try {
            val length = source.open(DataSpec(verse.address.toUri()))
            val copied = part.outputStream().use { source.copyTo(it) }
            if (copied == 0L || (length != C.LENGTH_UNSET.toLong() && copied != length)) {
                throw IOException("${verse.address} is cut off")
            }
            if (!part.renameTo(verse.file)) throw IOException("${verse.file} could not be saved")
            return copied
        } finally {
            source.close()
            part.delete()
        }
    }

    private suspend fun DataSource.copyTo(output: OutputStream): Long {
        val buffer = ByteArray(BUFFER_BYTES)
        var copied = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = read(buffer, 0, buffer.size)
            if (read == C.RESULT_END_OF_INPUT) return copied
            output.write(buffer, 0, read)
            copied += read
        }
    }

    private companion object {
        const val BUFFER_BYTES = 16 * 1024
    }
}
