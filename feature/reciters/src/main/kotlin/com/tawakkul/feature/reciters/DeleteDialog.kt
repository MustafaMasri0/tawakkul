package com.tawakkul.feature.reciters

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.component.localizedSize

@Composable
internal fun DeleteDialog(
    question: String,
    bytes: Long,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.reciters_delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.reciters_cancel)) } },
        title = { Text(question) },
        text = { Text(stringResource(R.string.reciters_delete_detail, localizedSize(bytes))) },
        tonalElevation = 0.dp,
        modifier = modifier,
    )
}
