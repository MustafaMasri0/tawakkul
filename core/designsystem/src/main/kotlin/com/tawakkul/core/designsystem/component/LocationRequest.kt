package com.tawakkul.core.designsystem.component

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable

@Composable
fun rememberLocationRequest(onAnswer: (allowed: Boolean) -> Unit): () -> Unit {
    val request = rememberLauncherForActivityResult(RequestPermission(), onAnswer)
    return { request.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
}
