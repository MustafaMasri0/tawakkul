package com.tawakkul.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.tawakkul.core.designsystem.R
import com.tawakkul.core.model.TextSizes

@Composable
fun TextSizeControl(
    size: Int,
    sizes: TextSizes,
    onSizeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val sliderLabel = stringResource(R.string.designsystem_text_size)
    var requested by remember { mutableIntStateOf(size) }
    val sizeText = localizedNumber(requested)
    val sliderState = rememberSliderState(
        value = size.toFloat(),
        steps = (sizes.max - sizes.min) / sizes.step - 1,
        trackRange = sizes.min.toFloat()..sizes.max.toFloat(),
    )
    val request = { next: Int ->
        requested = next
        sliderState.value = next.toFloat()
        onSizeChange(next)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.designsystem_card_gap)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        FilledTonalIconButton(
            onClick = { request(requested - sizes.step) },
            enabled = enabled && requested > sizes.min,
        ) {
            Icon(
                painter = painterResource(R.drawable.designsystem_ic_text_decrease),
                contentDescription = stringResource(R.string.designsystem_smaller_text),
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { value ->
                sliderState.value = value
                val next = sizes.nearest(value)
                if (next != requested) {
                    requested = next
                    onSizeChange(next)
                }
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics {
                contentDescription = sliderLabel
                stateDescription = sizeText
            },
        )
        FilledTonalIconButton(
            onClick = { request(requested + sizes.step) },
            enabled = enabled && requested < sizes.max,
        ) {
            Icon(
                painter = painterResource(R.drawable.designsystem_ic_text_increase),
                contentDescription = stringResource(R.string.designsystem_larger_text),
            )
        }
    }
}
