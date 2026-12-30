package com.tawakkul.feature.adhkar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.isArabicUi
import com.tawakkul.core.designsystem.theme.ReadingTypography
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AdhkarTextSize
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.quran.PassageText
import com.tawakkul.core.quran.QuranTextStyle

@Composable
internal fun DhikrText(
    dhikr: DhikrUi,
    settings: AdhkarSettings,
    modifier: Modifier = Modifier,
    chips: (@Composable () -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap)),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        val isInstruction = dhikr.dhikr.parts.all { it is DhikrPart.Note }
        dhikr.dhikr.parts.forEach { part ->
            when (part) {
                is DhikrPart.Words -> ArabicText(part.arabic, settings.textSize)

                is DhikrPart.Verses -> PassagePages(
                    dhikr.passages.firstOrNull { it.part == part },
                    settings.textSize,
                )

                is DhikrPart.Note -> NoteText(part.text, isInstruction, settings.textSize)
            }
        }
        chips?.invoke()
        if (!isArabicUi()) Meanings(dhikr, settings)
        BookDetails(dhikr)
    }
}

@Composable
internal fun MeaningChips(
    settings: AdhkarSettings,
    onSettingsChange: ((AdhkarSettings) -> AdhkarSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(
            dimensionResource(DesignR.dimen.designsystem_chip_spacing),
            Alignment.CenterHorizontally,
        ),
        modifier = modifier,
    ) {
        MeaningChip(R.string.adhkar_translation, settings.translation) { shown ->
            onSettingsChange { it.copy(translation = shown) }
        }
        MeaningChip(R.string.adhkar_transliteration, settings.transliteration) { shown ->
            onSettingsChange { it.copy(transliteration = shown) }
        }
    }
}

@Composable
private fun MeaningChip(label: Int, selected: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(
        selected = selected,
        onClick = { onChange(!selected) },
        label = { Text(stringResource(label), maxLines = 1) },
        leadingIcon = if (selected) {
            { Icon(painterResource(DesignR.drawable.designsystem_ic_check), contentDescription = null) }
        } else {
            null
        },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        border = null,
    )
}

@Composable
private fun ArabicText(text: String, size: Int) {
    Text(
        text = text,
        style = ReadingTypography.adhkarArabic.at(size).copy(localeList = LocaleList(ARABIC)),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PassagePages(passage: Passage?, size: Int) {
    val verseSize = with(LocalDensity.current) { size.sp.toDp() }
    passage?.pages?.forEach { (content, verses) ->
        PassageText(content, verses, QuranTextStyle(verseSize, VERSE_LINES), quote = passage.part)
    }
}

@Composable
private fun NoteText(text: BookText, isInstruction: Boolean, size: Int) {
    if (isInstruction && isArabicUi()) {
        ArabicText(text.arabic, size)
        return
    }
    Text(
        text = text.inUiLanguage(),
        style = if (isInstruction) ReadingTypography.translation.at(size) else MaterialTheme.typography.bodyMedium,
        color = if (isInstruction) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Meanings(dhikr: DhikrUi, settings: AdhkarSettings) {
    val words = dhikr.dhikr.parts.filterIsInstance<DhikrPart.Words>()
    if (settings.transliteration) {
        words.mapNotNull(DhikrPart.Words::transliteration).forEach {
            Text(
                text = it,
                style = ReadingTypography.transliteration.at(settings.textSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (settings.translation) {
        val wording = PassageWording(LocalResources.current, LocalConfiguration.current.locales[0])
        (words.mapNotNull(DhikrPart.Words::translation) + dhikr.passages.mapNotNull(wording::meaning)).forEach {
            Text(
                text = it,
                style = ReadingTypography.translation.at(settings.textSize),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BookDetails(dhikr: DhikrUi) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = dhikr.dhikr.source.inUiLanguage(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        dhikr.dhikr.virtue?.let { Unfolding(R.string.adhkar_virtue, it) }
        dhikr.dhikr.explanation?.let { Unfolding(R.string.adhkar_explanation, it) }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Unfolding(label: Int, text: BookText) {
    var isOpen by rememberSaveable(text) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (isOpen) HALF_TURN else 0f, MaterialTheme.motionScheme.fastSpatialSpec())
    val state = stringResource(if (isOpen) R.string.adhkar_unfolded else R.string.adhkar_folded)
    TextButton(
        onClick = { isOpen = !isOpen },
        contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
        modifier = Modifier.semantics { stateDescription = state },
    ) {
        Text(stringResource(label))
        Icon(
            painter = painterResource(DesignR.drawable.designsystem_ic_expand_more),
            contentDescription = null,
            modifier = Modifier
                .padding(start = ButtonDefaults.IconSpacing)
                .graphicsLayer { rotationZ = turn },
        )
    }
    AnimatedVisibility(isOpen) {
        Text(text = text.inUiLanguage(), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun BookText.inUiLanguage(): String = if (isArabicUi()) arabic else english

internal fun TextStyle.at(size: Int): TextStyle {
    val scale = size.toFloat() / AdhkarTextSize.DEFAULT
    return copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
}

private const val ARABIC = "ar"
private const val VERSE_LINES = 2.1f
private const val HALF_TURN = 180f
