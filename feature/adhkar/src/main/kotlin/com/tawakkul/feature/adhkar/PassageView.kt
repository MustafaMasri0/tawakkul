package com.tawakkul.feature.adhkar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tawakkul.core.designsystem.R as DesignR
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.PassageText
import com.tawakkul.core.quran.QuranTextStyle
import com.tawakkul.core.quran.surahName
import kotlinx.coroutines.flow.emptyFlow

@Composable
internal fun PassageView(
    passage: Passage,
    size: Int,
    recited: RecitedVerses?,
    actions: PassageActions?,
    modifier: Modifier = Modifier,
) {
    val reciting = recited?.takeIf { it.range == passage.range }
    val words by (reciting?.words ?: emptyFlow()).collectAsStateWithLifecycle(initialValue = null)
    val style = QuranTextStyle(with(LocalDensity.current) { size.sp.toDp() }, VERSE_LINES)
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_text_gap)),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        passage.pages.forEach { (content, verses) ->
            PassageText(
                content = content,
                verses = verses,
                style = style,
                quote = passage.part,
                highlight = reciting?.verse,
                recitedWords = { words },
            )
        }
        if (actions != null) PassageButtons(passage.range, reference(passage), recited, actions)
    }
}

@Composable
internal fun MulkOffer(recited: RecitedVerses?, actions: PassageActions, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.adhkar_mulk)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.adhkar_gap)),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(dimensionResource(R.dimen.adhkar_margin)),
        ) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                text = stringResource(R.string.adhkar_mulk_detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            PassageButtons(AlMulk, name, recited, actions)
        }
    }
}

@Composable
private fun PassageButtons(range: VerseRange, name: String, recited: RecitedVerses?, actions: PassageActions) {
    val isPlaying = recited?.range == range && recited.isPlaying
    val play = stringResource(if (isPlaying) R.string.adhkar_pause else R.string.adhkar_play)
    val open = stringResource(R.string.adhkar_open_in_mushaf)
    val playDescription = stringResource(R.string.adhkar_action_on, play, name)
    val openDescription = stringResource(R.string.adhkar_action_on, open, name)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.adhkar_gap),
            Alignment.CenterHorizontally,
        ),
    ) {
        FilledTonalButton(
            onClick = { actions.onPlay(range) },
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            modifier = Modifier.semantics { contentDescription = playDescription },
        ) {
            Icon(
                painter = painterResource(
                    if (isPlaying) DesignR.drawable.designsystem_ic_pause else DesignR.drawable.designsystem_ic_play,
                ),
                contentDescription = null,
                modifier = Modifier.padding(end = ButtonDefaults.IconSpacing).size(ButtonDefaults.IconSize),
            )
            Text(play)
        }
        TextButton(
            onClick = { actions.onOpen(range) },
            modifier = Modifier.semantics { contentDescription = openDescription },
        ) {
            Text(open)
        }
    }
}

@Composable
internal fun reference(passage: Passage): String {
    val (_, first, last) = passage.range
    val verses = if (first == last) {
        localizedNumber(first)
    } else {
        stringResource(R.string.adhkar_verse_range, localizedNumber(first), localizedNumber(last))
    }
    return stringResource(R.string.adhkar_verse_reference, surahName(passage.surah), verses)
}

private const val VERSE_LINES = 2.1f
