package com.tawakkul.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
fun rememberNotificationsAllowed(): Boolean {
    val notifications = NotificationManagerCompat.from(LocalContext.current)
    var allowed by remember { mutableStateOf(notifications.areNotificationsEnabled()) }
    LifecycleResumeEffect(notifications) {
        allowed = notifications.areNotificationsEnabled()
        onPauseOrDispose {}
    }
    return allowed
}
