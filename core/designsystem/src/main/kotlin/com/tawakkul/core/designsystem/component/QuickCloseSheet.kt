package com.tawakkul.core.designsystem.component

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCloseSheet(
    sheet: SheetState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = containerColor,
        modifier = modifier,
    ) {
        val scope = rememberCoroutineScope()
        val close = { scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() } }
        BackHandler(enabled = !sheet.isVisible) { close() }
        BackPressedBeforeFocus { close() }
        content()
    }
}

@Composable
private fun BackPressedBeforeFocus(onBack: () -> Unit) {
    val view = LocalView.current
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(view) {
        var pressedHere = false
        val listener = ViewCompat.OnUnhandledKeyEventListenerCompat { _, event ->
            if (event.keyCode != KeyEvent.KEYCODE_BACK) return@OnUnhandledKeyEventListenerCompat false
            val released = event.action == KeyEvent.ACTION_UP
            val missedPress = released && !event.isCanceled && !pressedHere
            pressedHere = !released && (pressedHere || event.repeatCount == 0)
            if (missedPress) currentOnBack()
            missedPress
        }
        ViewCompat.addOnUnhandledKeyEventListener(view, listener)
        onDispose { ViewCompat.removeOnUnhandledKeyEventListener(view, listener) }
    }
}
