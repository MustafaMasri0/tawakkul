package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

@Composable
internal fun DhikrTools(
    dhikr: DhikrUi,
    sharing: DhikrSharing,
    onFavorite: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.End, modifier = modifier.fillMaxWidth()) {
        FavoriteButton(dhikr.isFavorite, onFavorite)
        IconButton(onClick = { sharing.copy(dhikr) }) {
            Icon(painterResource(R.drawable.adhkar_ic_copy), stringResource(R.string.adhkar_copy))
        }
        IconButton(onClick = { sharing.share(dhikr) }) {
            Icon(painterResource(R.drawable.adhkar_ic_share), stringResource(R.string.adhkar_share))
        }
    }
}

@Composable
internal fun FavoriteButton(isFavorite: Boolean, onFavorite: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    IconToggleButton(checked = isFavorite, onCheckedChange = onFavorite, modifier = modifier) {
        Icon(
            painter = painterResource(
                if (isFavorite) R.drawable.adhkar_ic_favorite_filled else R.drawable.adhkar_ic_favorite,
            ),
            contentDescription = stringResource(R.string.adhkar_favorite),
        )
    }
}
