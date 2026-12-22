package com.tawakkul.feature.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.core.designsystem.theme.PageColors
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.PageColour

@Composable
internal fun PageColourGroup(selected: PageColour, onSelect: (PageColour) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        PageColour.entries.forEach { colour ->
            PageColourOption(
                colour = colour,
                selected = colour == selected,
                onSelect = { onSelect(colour) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PageColourOption(
    colour: PageColour,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (start, end) = colour.swatch()
    val border = if (selected) {
        BorderStroke(dimensionResource(R.dimen.reader_swatch_selected), MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(dimensionResource(R.dimen.reader_swatch_outline), MaterialTheme.colorScheme.outlineVariant)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_sheet_label_gap)),
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = border,
            modifier = Modifier.size(dimensionResource(R.dimen.reader_swatch_size)),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.halves(start.paper, end.paper)) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.reader_ic_check),
                        contentDescription = null,
                        tint = if (start == end) start.ink else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Text(
            text = stringResource(colour.label),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}

private fun Modifier.halves(start: Color, end: Color) = drawBehind {
    val half = Size(size.width / 2, size.height)
    drawRect(start, size = half)
    drawRect(end, topLeft = Offset(half.width, 0f), size = half)
}

private fun PageColour.swatch(): Pair<PageColors, PageColors> {
    val light = TawakkulTheme.pageColorsOf(ReadingMode.Light)
    val night = TawakkulTheme.pageColorsOf(ReadingMode.Night)
    val sepia = TawakkulTheme.pageColorsOf(ReadingMode.Sepia)
    return when (this) {
        PageColour.Automatic -> light to night
        PageColour.Light -> light to light
        PageColour.Sepia -> sepia to sepia
        PageColour.Night -> night to night
    }
}

private val PageColour.label: Int
    get() = when (this) {
        PageColour.Automatic -> R.string.reader_page_colour_automatic
        PageColour.Light -> R.string.reader_page_colour_light
        PageColour.Sepia -> R.string.reader_page_colour_sepia
        PageColour.Night -> R.string.reader_page_colour_night
    }
