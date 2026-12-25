package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

@Composable
fun FittedText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
) {
    Text(
        text = text,
        autoSize = TextAutoSize.StepBased(
            minFontSize = MaterialTheme.typography.labelSmall.fontSize * SMALLEST,
            maxFontSize = style.fontSize,
        ),
        maxLines = 1,
        style = style.copy(fontFeatureSettings = TABULAR_NUMBERS),
        color = color,
        textAlign = textAlign,
        modifier = modifier,
    )
}

private const val SMALLEST = 0.6f
private const val TABULAR_NUMBERS = "tnum"
