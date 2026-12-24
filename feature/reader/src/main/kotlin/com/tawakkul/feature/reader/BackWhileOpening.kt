package com.tawakkul.feature.reader

import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackWhileOpening(sheet: SheetState, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = !sheet.isVisible) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }
}
