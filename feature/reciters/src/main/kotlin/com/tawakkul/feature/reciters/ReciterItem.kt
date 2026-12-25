package com.tawakkul.feature.reciters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber

@Composable
internal fun ReciterCircle(chosen: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(dimensionResource(R.dimen.reciters_circle))
            .clip(CircleShape)
            .background(if (chosen) colors.primary else LocalContentColor.current.copy(alpha = BLANK_ALPHA)),
    ) {
        if (chosen) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
            )
        }
    }
}

@Composable
internal fun recitationFacts(recitation: Recitation, savedSurahs: Int): String {
    val style = stringResource(recitation.style.label)
    val saved = when (savedSurahs) {
        0 -> return style
        SURAHS -> stringResource(R.string.reciters_downloaded)
        else -> stringResource(R.string.reciters_count, localizedNumber(savedSurahs), localizedNumber(SURAHS))
    }
    return stringResource(R.string.reciters_facts, style, saved)
}

internal const val SURAHS = 114
private const val BLANK_ALPHA = 0.12f
