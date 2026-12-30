package com.tawakkul.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.graphics.shapes.Morph
import com.tawakkul.core.designsystem.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DhikrCounter(count: Int, target: Int?, onCount: () -> Unit, modifier: Modifier = Modifier) {
    val isComplete = target != null && count >= target
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val star by animateFloatAsState(if (isComplete) 1f else 0f, motion.defaultSpatialSpec())
    val fill by animateColorAsState(
        if (isComplete) colors.tertiaryContainer else colors.primaryContainer,
        motion.defaultEffectsSpec(),
    )
    val ink by animateColorAsState(
        if (isComplete) colors.onTertiaryContainer else colors.onPrimaryContainer,
        motion.defaultEffectsSpec(),
    )
    val pulse = pulseOn(count)
    val morph = remember { Morph(CounterCookie, EightPointStar) }
    val state = when {
        isComplete -> stringResource(R.string.designsystem_count_complete)
        target == null -> localizedNumber(count)
        else -> countOf(count, target)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = pulse.value
                scaleY = pulse.value
            }
            .drawWithCache {
                val path = morph.toPath(star)
                path.transform(Matrix().apply { scale(size.width, size.height) })
                onDrawBehind { drawPath(path, fill) }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.designsystem_count),
                role = Role.Button,
                onClick = onCount,
            )
            .semantics {
                stateDescription = state
                liveRegion = LiveRegionMode.Polite
            }
            .padding(dimensionResource(R.dimen.designsystem_counter_padding)),
    ) {
        CounterText(count, target, ink)
    }
}

@Composable
private fun ColumnScope.CounterText(count: Int, target: Int?, color: Color) {
    val type = MaterialTheme.typography
    Text(
        text = localizedNumber(count),
        style = type.displayMedium.copy(fontFeatureSettings = "tnum"),
        autoSize = type.displayMedium.shrinking(),
        maxLines = 1,
        color = color,
        modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {},
    )
    if (target == null) return
    Text(
        text = countOf(count, target),
        style = type.labelLarge,
        autoSize = type.labelLarge.shrinking(),
        maxLines = 1,
        color = color,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

@Composable
fun countOf(count: Int, total: Int): String =
    stringResource(R.string.designsystem_of, localizedNumber(count), localizedNumber(total))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun pulseOn(count: Int): Animatable<Float, *> {
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val pulse = remember { Animatable(1f) }
    var shown by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        val counted = count == shown + 1
        shown = count
        if (counted) {
            pulse.animateTo(PULSE, spring)
            pulse.animateTo(1f, spring)
        }
    }
    return pulse
}

private fun TextStyle.shrinking() = TextAutoSize.StepBased(minFontSize = fontSize * SMALLEST, maxFontSize = fontSize)

private const val PULSE = 0.96f
private const val SMALLEST = 0.5f
