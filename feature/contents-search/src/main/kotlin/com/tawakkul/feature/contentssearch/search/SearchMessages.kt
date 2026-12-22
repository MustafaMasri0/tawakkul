package com.tawakkul.feature.contentssearch.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.tawakkul.feature.contentssearch.R

@Composable
internal fun NoMatches(translationName: String?, onSearchTranslation: () -> Unit, modifier: Modifier = Modifier) {
    StateMessage(
        icon = R.drawable.contentssearch_ic_search_off,
        title = stringResource(R.string.contentssearch_no_matches),
        body = if (translationName == null) {
            stringResource(R.string.contentssearch_no_matches_hint)
        } else {
            stringResource(R.string.contentssearch_translation_matches, translationName)
        },
        modifier = modifier,
    ) {
        if (translationName != null) {
            FilledTonalButton(onClick = onSearchTranslation) {
                Text(stringResource(R.string.contentssearch_search_translation))
            }
        }
    }
}

@Composable
internal fun StateMessage(
    icon: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    val spacing = dimensionResource(R.dimen.contentssearch_state_spacing)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = dimensionResource(R.dimen.contentssearch_state_top), bottom = spacing * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.contentssearch_state_icon)),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}
