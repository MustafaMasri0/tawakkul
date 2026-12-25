package com.tawakkul.core.audio.download

import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ForegroundInfo
import com.tawakkul.core.audio.R
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.quran.surahName
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class DownloadNotification @Inject constructor(
    @ApplicationContext private val context: Context,
    private val quran: QuranRepository,
) {
    suspend fun of(download: SurahRecitation, percent: Int): ForegroundInfo {
        val localized = ContextCompat.getContextForLanguage(context)
        val surah = quran.surahs().first { it.number == download.surah }
        val name = surahName(surah, localized.resources.configuration.locales[0])
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(localized.getString(R.string.audio_downloads_channel))
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(DesignR.drawable.designsystem_ic_download)
            .setContentTitle(localized.getString(R.string.audio_downloading, name))
            .setContentText(localized.getString(download.recitation.reciter))
            .setProgress(PERCENT, percent, false)
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(ID, notification)
        }
    }

    private fun openApp(): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?.let { PendingIntent.getActivity(context, ID, it, PendingIntent.FLAG_IMMUTABLE) }

    private companion object {
        const val CHANNEL = "downloads"
        const val ID = 2_001
        const val PERCENT = 100
    }
}
