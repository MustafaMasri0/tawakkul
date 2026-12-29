package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import com.tawakkul.core.designsystem.component.ScreenTopBar
import com.tawakkul.core.designsystem.component.formatDigits
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.OwnDhikr
import java.util.Locale

@Composable
internal fun OwnDhikrFormScreen(
    state: OwnDhikrFormUiState,
    onSave: (String, Int?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = state as? OwnDhikrFormUiState.Ready
    val title = if (ready != null && ready.dhikr != null) R.string.adhkar_edit_own else R.string.adhkar_add
    val snackbars = remember { SnackbarHostState() }
    val saving = ready?.saving ?: Saving()
    val close by rememberUpdatedState(onBack)
    val notSaved = stringResource(R.string.adhkar_not_saved)
    LaunchedEffect(saving.isDone) { if (saving.isDone) close() }
    LaunchedEffect(saving.failures) { if (saving.failures > 0) snackbars.showSnackbar(notSaved) }
    Scaffold(
        modifier = modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = { ScreenTopBar(title = stringResource(title), onBack = onBack) },
    ) { padding ->
        if (ready != null) {
            Form(ready.dhikr, saving.canSave, onSave, Modifier.padding(padding))
        }
    }
}

@Composable
private fun Form(dhikr: OwnDhikr?, canSave: Boolean, onSave: (String, Int?) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val text = rememberTextFieldState(dhikr?.text.orEmpty())
    val target = rememberTextFieldState(dhikr?.target?.let { localizedNumber(it) }.orEmpty())
    val number = ArabicSearchText.westernDigits(target.text.toString()).toIntOrNull()
    val isZero = number == 0
    val focus = remember { FocusRequester() }
    var hasAsked by rememberSaveable { mutableStateOf(dhikr != null) }
    LaunchedEffect(focus) {
        if (!hasAsked) focus.requestFocus()
        hasAsked = true
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap)),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.adhkar_margin)),
    ) {
        OutlinedTextField(
            state = text,
            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
            label = { Text(stringResource(R.string.adhkar_own_text)) },
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        OutlinedTextField(
            state = target,
            label = { Text(stringResource(R.string.adhkar_target)) },
            supportingText = {
                Text(stringResource(if (isZero) R.string.adhkar_target_zero else R.string.adhkar_target_hint))
            },
            isError = isZero,
            inputTransformation = remember(locale) { digitsOf(locale) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onSave(text.text.toString().trim(), number) },
            enabled = canSave && text.text.isNotBlank() && !isZero,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.adhkar_save)) }
    }
}

private fun digitsOf(locale: Locale) = InputTransformation {
    val typed = toString()
    val digits = ArabicSearchText.westernDigits(typed).filter { it in '0'..'9' }.take(MOST_DIGITS)
    val shown = formatDigits(digits, locale)
    if (shown != typed) replace(0, length, shown)
}

private const val MOST_DIGITS = 5
