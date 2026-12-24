package com.tawakkul.core.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSessionService
import com.tawakkul.core.designsystem.R as DesignR

@OptIn(UnstableApi::class)
class RecitationService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelName(R.string.audio_channel)
                .build()
                .apply { setSmallIcon(DesignR.drawable.designsystem_ic_graphic_eq) },
        )
        val player = ExoPlayer.Builder(this).forRecitation(this, DefaultHttpDataSource.Factory()).build()
        session = MediaSession.Builder(this, VersePlayer(player))
            .setCallback(VerseByVerse(packageName))
            .apply { openRecitation()?.let(::setSessionActivity) }
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private fun openRecitation(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        launch.putExtra(EXTRA_OPEN_RECITATION, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            this,
            0,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val EXTRA_OPEN_RECITATION = "com.tawakkul.open_recitation"
    }
}

@OptIn(UnstableApi::class)
internal class VerseByVerse(private val ownPackage: String) : MediaSession.Callback {
    override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): ConnectionResult {
        val allowed = if (controller.isTrusted) {
            ConnectionResult.DEFAULT_PLAYER_COMMANDS
        } else {
            ConnectionResult.DEFAULT_UNTRUSTED_PLAYER_COMMANDS
        }
        val commands = allowed.buildUpon()
            .remove(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (controller.packageName != ownPackage) {
            commands.removeAll(Player.COMMAND_SET_MEDIA_ITEM, Player.COMMAND_CHANGE_MEDIA_ITEMS)
        }
        return ConnectionResult.AcceptedResultBuilder(session, controller)
            .setAvailablePlayerCommands(commands.build())
            .build()
    }
}
