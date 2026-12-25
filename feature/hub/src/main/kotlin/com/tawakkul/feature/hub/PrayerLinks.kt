package com.tawakkul.feature.hub

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.R as DesignR

@Composable
internal fun PrayerLinks(onOpenQibla: () -> Unit, onOpenMonth: () -> Unit, modifier: Modifier = Modifier) {
    val gap = dimensionResource(R.dimen.hub_button_gap)
    Row(
        horizontalArrangement = Arrangement.spacedBy(gap),
        modifier = modifier.padding(horizontal = gap).height(IntrinsicSize.Min),
    ) {
        val equal = Modifier.weight(1f).fillMaxHeight()
        LinkButton(R.string.hub_qibla, DesignR.drawable.designsystem_ic_explore, onOpenQibla, equal)
        LinkButton(R.string.hub_month, R.drawable.hub_ic_calendar_month, onOpenMonth, equal)
    }
}

@Composable
private fun LinkButton(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        modifier = modifier,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(label))
    }
}
