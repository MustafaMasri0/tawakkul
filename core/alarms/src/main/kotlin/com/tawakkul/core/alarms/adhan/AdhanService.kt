package com.tawakkul.core.alarms.adhan

import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tawakkul.core.alarms.AdhanRequest
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.alarms.alarm
import com.tawakkul.core.alarms.notify.PrayerNotifications
import com.tawakkul.core.alarms.putAlarm
import com.tawakkul.core.audio.RecitationPlayer
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AdhanService : Service() {
    @Inject
    internal lateinit var files: AdhanFiles

    @Inject
    internal lateinit var notifications: PrayerNotifications

    @Inject
    lateinit var recitations: Lazy<RecitationPlayer>

    private var player: ExoPlayer? = null
    private var volumeKeys: VolumeKeys? = null
    private var focus: AdhanFocus? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val request = intent?.takeIf { it.action == ACTION_PLAY }?.request()
        if (request == null) stop() else play(request)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    private fun play(request: AdhanRequest) {
        release()
        startForeground(PrayerNotifications.PRAYER_ID, notifications.adhan(request.alarm))
        notifications.forgetReminder()
        val recitation = recitations.get()
        if (recitation.playback.value?.status?.isActive == true) recitation.pause()
        focus = AdhanFocus(this) { finish(request.alarm, withSound = false) }
        if (focus?.request() != true) {
            finish(request.alarm, withSound = false)
            return
        }
        volumeKeys = VolumeKeys(this, ::stop)
        val source = Uri.fromFile(files.file(request.recording))
        val parts = request.recording.parts(request.takbirOnly)
        player = adhanPlayer(this, C.USAGE_ALARM, source, parts, request.volume).apply {
            addListener(Ending(request.alarm))
        }
    }

    private fun stop() {
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun finish(alarm: PrayerAlarm, withSound: Boolean) {
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        notifications.show(alarm, withSound)
        stopSelf()
    }

    private fun release() {
        focus?.abandon()
        focus = null
        player?.release()
        player = null
        volumeKeys?.release()
        volumeKeys = null
    }

    private inner class Ending(private val alarm: PrayerAlarm) : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val failed = player.playerError != null
            if (failed || player.playbackState == Player.STATE_ENDED) finish(alarm, withSound = failed)
        }
    }

    internal companion object {
        const val ACTION_PLAY = "com.tawakkul.adhan.play"
        const val ACTION_STOP = "com.tawakkul.adhan.stop"
        private const val RECORDING = "recording"
        private const val TAKBIR_ONLY = "takbir_only"
        private const val VOLUME = "volume"

        fun play(context: Context, request: AdhanRequest): Intent = Intent(context, AdhanService::class.java)
            .setAction(ACTION_PLAY)
            .putAlarm(request.alarm)
            .putExtra(RECORDING, request.recording.name)
            .putExtra(TAKBIR_ONLY, request.takbirOnly)
            .putExtra(VOLUME, request.volume)

        fun stop(context: Context): Intent = Intent(context, AdhanService::class.java).setAction(ACTION_STOP)

        private fun Intent.request(): AdhanRequest? {
            val alarm = alarm()
            val recording = AdhanRecording.entries.find { it.name == getStringExtra(RECORDING) }
            return if (alarm == null || recording == null) {
                null
            } else {
                AdhanRequest(alarm, recording, getBooleanExtra(TAKBIR_ONLY, false), getFloatExtra(VOLUME, 1f))
            }
        }
    }
}
