package com.tawakkul.core.alarms.silence

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.service.notification.Condition
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import com.tawakkul.core.alarms.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

interface PhoneSilencer {
    val allowed: Flow<Boolean>

    val isAllowed: Boolean

    fun silence()

    fun restore(): Boolean
}

internal class SystemPhoneSilencer @Inject constructor(@ApplicationContext private val context: Context) :
    PhoneSilencer {
    private val notifications = checkNotNull(context.getSystemService<NotificationManager>())
    private val audio = checkNotNull(context.getSystemService<AudioManager>())
    private val condition = "condition://${context.packageName}/prayer".toUri()

    override val isAllowed: Boolean get() = notifications.isNotificationPolicyAccessGranted

    override val allowed: Flow<Boolean> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(isAllowed)
            }
        }
        val changes = IntentFilter(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
        ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(isAllowed)
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate().distinctUntilChanged()

    override fun silence() {
        ifAllowed {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rule = notifications.automaticZenRules.keys.firstOrNull()
                    ?: notifications.addAutomaticZenRule(rule())
                setPraying(rule, Condition.STATE_TRUE)
            } else {
                audio.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
        }
    }

    override fun restore() = ifAllowed {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notifications.automaticZenRules.keys.forEach { setPraying(it, Condition.STATE_FALSE) }
        } else if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun rule() = AutomaticZenRule(
        name(),
        null,
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.component
            ?: ComponentName(context, context.javaClass),
        condition,
        null,
        NotificationManager.INTERRUPTION_FILTER_ALARMS,
        true,
    )

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun setPraying(rule: String, state: Int) =
        notifications.setAutomaticZenRuleState(rule, Condition(condition, name(), state))

    private fun name() = ContextCompat.getContextForLanguage(context).getString(R.string.alarms_silent_mode)

    private fun ifAllowed(change: () -> Unit): Boolean = try {
        isAllowed.also { if (it) change() }
    } catch (error: SecurityException) {
        Log.w("PhoneSilencer", "The phone took the permission away", error)
        false
    }
}
