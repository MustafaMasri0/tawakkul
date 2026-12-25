package com.tawakkul.core.designsystem.component

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri

enum class PhoneSetting { App, Notifications, ExactAlarms, Sound, DoNotDisturbAccess }

@Composable
fun rememberPhoneSettings(): (PhoneSetting) -> Unit {
    val context = LocalContext.current
    return { setting ->
        try {
            context.startActivity(setting.page(context))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(PhoneSetting.App.page(context))
        }
    }
}

private fun PhoneSetting.page(context: Context): Intent {
    val app = "package:${context.packageName}".toUri()
    val appPage = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app)
    return when (this) {
        PhoneSetting.App -> appPage

        PhoneSetting.Notifications -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

        PhoneSetting.ExactAlarms -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app)
        } else {
            appPage
        }

        PhoneSetting.Sound -> Intent(Settings.ACTION_SOUND_SETTINGS)

        PhoneSetting.DoNotDisturbAccess -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    }
}
