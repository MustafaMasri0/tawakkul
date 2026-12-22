package com.tawakkul.feature.contentssearch.contents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.feature.contentssearch.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContentsSearchBar(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.contentssearch_search_label)
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SearchBarDefaults.InputFieldHeight)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        shape = SearchBarDefaults.inputFieldShape,
        color = SearchBarDefaults.colors().containerColor,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.contentssearch_screen_margin),
                vertical = dimensionResource(R.dimen.contentssearch_chip_spacing),
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.contentssearch_screen_margin)),
        ) {
            Icon(painter = painterResource(DesignR.drawable.designsystem_ic_search), contentDescription = null)
            Text(
                text = stringResource(R.string.contentssearch_search_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
