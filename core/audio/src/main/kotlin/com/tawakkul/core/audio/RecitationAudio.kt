package com.tawakkul.core.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import com.tawakkul.core.audio.download.RecitationFiles

@OptIn(UnstableApi::class)
internal fun savedOrRemoteAudio(
    context: Context,
    files: RecitationFiles = RecitationFiles(context),
    remote: DataSource.Factory = DefaultDataSource.Factory(context),
): DataSource.Factory = ResolvingDataSource.Factory(remote) { request ->
    files.savedCopyOf(request.uri)?.let { request.withUri(Uri.fromFile(it)) } ?: request
}
