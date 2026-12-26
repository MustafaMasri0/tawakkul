package com.tawakkul.core.audio.download

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import com.tawakkul.core.audio.di.RemoteAudio
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

@OptIn(UnstableApi::class)
class AudioFetcher @Inject internal constructor(@RemoteAudio private val audio: DataSource.Factory) {
    suspend fun fetch(address: String, file: File, expected: Long? = null): Long {
        val part = File(file.parentFile, "${file.name}.${address.hashCode().toUInt().toString(PART_RADIX)}.$PART")
        val start = part.length()
        if (start == expected) return save(part, file, start)
        val source = audio.createDataSource()
        return try {
            save(part, file, source.append(address, part, start, expected))
        } catch (error: IOException) {
            if (error.spoils()) part.delete()
            throw error
        } finally {
            source.close()
        }
    }

    private suspend fun DataSource.append(address: String, part: File, start: Long, expected: Long?): Long {
        val length = open(address, start, expected)
        val copied = start + FileOutputStream(part, true).use { copyTo(it) }
        if (copied == 0L || (length != C.LENGTH_UNSET.toLong() && copied != start + length)) {
            throw IOException("$address is cut off")
        }
        return copied
    }

    private fun IOException.spoils() = this is UnusableCopyException ||
        (this is InvalidResponseCodeException && responseCode == RANGE_NOT_SATISFIABLE)

    private fun save(part: File, file: File, bytes: Long): Long {
        if (!part.renameTo(file)) throw UnusableCopyException("$file could not be saved")
        file.unfinishedCopies().forEach(File::delete)
        return bytes
    }

    private fun DataSource.open(address: String, start: Long, expected: Long?): Long {
        val length = open(DataSpec.Builder().setUri(address.toUri()).setPosition(start).build())
        if (expected != null && length != C.LENGTH_UNSET.toLong() && start + length != expected) {
            throw UnusableCopyException("$address is a different file")
        }
        return length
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

    private class UnusableCopyException(message: String) : IOException(message)

    private companion object {
        const val BUFFER_BYTES = 16 * 1024
        const val PART_RADIX = 36
        const val RANGE_NOT_SATISFIABLE = 416
    }
}

fun File.unfinishedCopies(): List<File> =
    parentFile?.listFiles { copy: File -> copy.name.startsWith("$name.") && copy.extension == PART }.orEmpty().toList()

private const val PART = "part"
