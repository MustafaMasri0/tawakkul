package com.tawakkul.feature.hub

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.clockTime
import com.tawakkul.core.designsystem.component.countdownTo
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.component.localizedDigits
import com.tawakkul.core.designsystem.component.prayerName
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
internal fun NowCard(times: PrayerTimes.Ready, onChangeCity: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val date = times.now.toLocalDate()
    Surface(
        shape = MaterialTheme.shapes.largeIncreased.copy(
            bottomStart = MaterialTheme.shapes.extraSmall.bottomStart,
            bottomEnd = MaterialTheme.shapes.extraSmall.bottomEnd,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(
                horizontal = dimensionResource(R.dimen.hub_card_padding),
                vertical = dimensionResource(R.dimen.hub_card_padding_vertical),
            ),
        ) {
            Text(clockTime(times.now.toLocalTime()), style = MaterialTheme.typography.displayMedium)
            Text(
                text = localizedDigits(date.gregorian(locale)),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = dimensionResource(R.dimen.hub_line_gap)),
            )
            Text(localizedDigits(date.hijri(locale)), style = MaterialTheme.typography.bodyMedium)
            CityButton(times.place.city.name(isArabicUi()), onChangeCity)
            Countdown(countdownTo(prayerName(times.next.prayer, times.next.isJumuah), times.countdown))
        }
    }
}

@Composable
private fun CityButton(city: String, onClick: () -> Unit) {
    val description = stringResource(R.string.hub_change_city, city)
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(end = dimensionResource(R.dimen.hub_button_gap)),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Icon(
            painter = painterResource(DesignR.drawable.designsystem_ic_location_on),
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.hub_small_icon)),
        )
        Spacer(Modifier.width(dimensionResource(R.dimen.hub_line_gap)))
        Text(city)
    }
}

@Composable
private fun Countdown(text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.hub_countdown_gap)),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = dimensionResource(R.dimen.hub_countdown_height))
                .padding(
                    start = dimensionResource(R.dimen.hub_countdown_start),
                    end = dimensionResource(R.dimen.hub_countdown_end),
                ),
        ) {
            Icon(
                painter = painterResource(DesignR.drawable.designsystem_ic_schedule),
                contentDescription = null,
                modifier = Modifier.size(dimensionResource(R.dimen.hub_small_icon)),
            )
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun LocalDate.gregorian(locale: Locale): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale).format(this)

private fun LocalDate.hijri(locale: Locale): String {
    val ummAlQura = Locale.Builder().setLocale(locale).setUnicodeLocaleKeyword("ca", "islamic-umalqura").build()
    val format = SimpleDateFormat("d MMMM y", ummAlQura)
    format.timeZone = TimeZone.GMT_ZONE
    return format.format(Date.from(atStartOfDay(ZoneOffset.UTC).toInstant()))
}
