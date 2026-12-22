package com.tawakkul.feature.reader

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.navigation.SidePanel

@Composable
internal fun ShowJump(jump: PendingJump?, scroller: ReaderScroller, focus: FocusRequester, onShow: () -> Unit) {
    val inputMode = LocalInputModeManager.current
    val currentShow by rememberUpdatedState(onShow)
    LaunchedEffect(jump) {
        if (jump == null) return@LaunchedEffect
        scroller.jumpTo(jump.verse)
        focus.takeFromTouchedField(inputMode)
        currentShow()
    }
}

@Composable
internal fun KeepReaderFocused(focus: FocusRequester, panel: SidePanel?) {
    val inputMode = LocalInputModeManager.current
    val shown = panel?.shown
    LaunchedEffect(focus, shown) {
        when {
            shown == null -> focus.requestFocus()
            panel.showsSearch -> Unit
            else -> focus.takeFromTouchedField(inputMode)
        }
    }
}

private fun FocusRequester.takeFromTouchedField(inputMode: InputModeManager) {
    val keyboardUserKeepsTheirPlace = inputMode.inputMode == InputMode.Keyboard
    if (!keyboardUserKeepsTheirPlace) requestFocus()
}

@Composable
internal fun Modifier.readerInput(
    focus: FocusRequester,
    volumeKeysTurnPages: Boolean,
    onTurn: (Int) -> Unit,
    onToggleBars: () -> Unit,
    onOpenSearch: () -> Unit,
): Modifier {
    val toggleLabel = stringResource(R.string.reader_toggle_bars)
    val toggle by rememberUpdatedState(onToggleBars)
    return focusRequester(focus)
        .focusable()
        .onPreviewKeyEvent { event -> readerKey(event.nativeKeyEvent, volumeKeysTurnPages, onTurn, onOpenSearch) }
        .pointerInput(Unit) { detectTapGestures { toggle() } }
        .semantics {
            customActions = listOf(
                CustomAccessibilityAction(toggleLabel) {
                    toggle()
                    true
                },
            )
        }
}

private fun readerKey(
    event: KeyEvent,
    volumeKeysTurnPages: Boolean,
    turnPage: (Int) -> Unit,
    openSearch: () -> Unit,
): Boolean {
    val down = event.action == KeyEvent.ACTION_DOWN
    val pageDelta = when (event.keyCode) {
        KeyEvent.KEYCODE_VOLUME_DOWN -> 1
        KeyEvent.KEYCODE_VOLUME_UP -> -1
        else -> null
    }?.takeIf { volumeKeysTurnPages }
    val search = event.keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed
    if (down && pageDelta != null) turnPage(pageDelta)
    if (down && search && event.repeatCount == 0) openSearch()
    return pageDelta != null || search
}
