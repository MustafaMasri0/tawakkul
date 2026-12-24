package com.tawakkul.core.designsystem.component

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable

@Composable
fun rememberNotificationRequest(): () -> Unit {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return {}
    val request = rememberLauncherForActivityResult(RequestPermission()) {}
    val activity = LocalActivity.current
    return {
        val refused = activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
        if (!refused) request.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
