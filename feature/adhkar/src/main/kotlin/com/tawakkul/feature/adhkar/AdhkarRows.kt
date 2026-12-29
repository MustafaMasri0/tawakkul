package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.NumberCookie
import com.tawakkul.core.designsystem.theme.ReadingTypography
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MatchedText

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(
                start = dimensionResource(R.dimen.adhkar_margin),
                top = dimensionResource(R.dimen.adhkar_page_bottom),
                bottom = dimensionResource(R.dimen.adhkar_section_bottom),
            )
            .semantics { heading() },
    )
}

@Composable
internal fun LinkRow(title: String, detail: String, icon: Int, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = rowColors(),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = {
            Icon(painterResource(DesignR.drawable.designsystem_ic_chevron_right), contentDescription = null)
        },
        supportingContent = { Text(detail) },
    ) {
        Text(title)
    }
}

@Composable
internal fun ChapterRow(chapter: AdhkarChapter, index: Int, count: Int, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = rowColors(),
        leadingContent = { NumberCookie(chapter.number) },
    ) {
        Text(chapter.title.inUiLanguage())
    }
}

@Composable
internal fun DhikrRow(text: AnnotatedString, detail: String, index: Int, count: Int, onClick: () -> Unit) {
    val isArabic = ArabicSearchText.containsArabic(text.text)
    val style = if (isArabic) ReadingTypography.longArabic else MaterialTheme.typography.bodyLarge
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = rowColors(),
        supportingContent = { Text(detail) },
    ) {
        Text(
            text = text,
            style = style.copy(textDirection = TextDirection.Content),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

internal fun plain(text: String) = AnnotatedString(text)

@Composable
internal fun MatchedText.highlighted(): AnnotatedString {
    val tint = MaterialTheme.colorScheme.primary
    val first = matches.first().first
    val start = if (first <= LEAD) 0 else text.indexOf(' ', first - LEAD).takeIf { it in 0..<first }?.plus(1) ?: first
    val lead = if (start == 0) "" else ELLIPSIS
    return buildAnnotatedString {
        append(lead + text.substring(start))
        matches.forEach {
            addStyle(SpanStyle(color = tint), it.first - start + lead.length, it.last + 1 - start + lead.length)
        }
    }
}

@Composable
internal fun EmptyMessage(icon: Int, title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap)),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(dimensionResource(R.dimen.adhkar_page_bottom)),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(dimensionResource(R.dimen.adhkar_empty_icon)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun rowColors() = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

private const val LEAD = 20
private const val ELLIPSIS = "… "
