package com.tawakkul.core.audio.download

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import java.io.IOException

@OptIn(UnstableApi::class)
internal class FakeAudioHost : DataSource.Factory {
    val asked = mutableListOf<String>()
    var missing = emptySet<String>()
    var cutOff = emptySet<String>()
    var onAsked: (String) -> Unit = {}

    override fun createDataSource(): DataSource = Source()

    private inner class Source : BaseDataSource(true) {
        private var address: Uri? = null
        private var left = 0

        override fun open(dataSpec: DataSpec): Long {
            val name = checkNotNull(dataSpec.uri.lastPathSegment).substringBefore('.')
            asked += name
            onAsked(name)
            if (name in missing) throw IOException("$name is missing")
            address = dataSpec.uri
            left = if (name in cutOff) FILE_BYTES / 2 else FILE_BYTES
            return FILE_BYTES.toLong()
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (left == 0) return C.RESULT_END_OF_INPUT
            val count = minOf(left, length)
            left -= count
            return count
        }

        override fun getUri(): Uri? = address

        override fun close() {
            address = null
        }
    }

    companion object {
        const val FILE_BYTES = 40_000
    }
}
