package com.tawakkul.core.audio

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

internal interface PlayerConnection {
    suspend fun connect(onLost: () -> Unit): Player

    fun release()
}

internal class SessionPlayerConnection @Inject constructor(@ApplicationContext private val context: Context) :
    PlayerConnection {
    private var controller: MediaController? = null

    override suspend fun connect(onLost: () -> Unit): Player {
        controller?.takeIf(MediaController::isConnected)?.let { return it }
        val service = ComponentName(context, RecitationService::class.java)
        val connecting = MediaController.Builder(context, SessionToken(context, service))
            .setListener(
                object : MediaController.Listener {
                    override fun onDisconnected(controller: MediaController) = onLost()
                },
            )
            .buildAsync()
        return suspendCancellableCoroutine { continuation ->
            connecting.addListener(
                { if (!connecting.isCancelled) continuation.resume(connecting.get().also { controller = it }) },
                ContextCompat.getMainExecutor(context),
            )
            continuation.invokeOnCancellation { MediaController.releaseFuture(connecting) }
        }
    }

    override fun release() {
        controller?.release()
        controller = null
    }
}
