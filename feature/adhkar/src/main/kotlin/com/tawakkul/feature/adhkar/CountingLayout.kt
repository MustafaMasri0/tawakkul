package com.tawakkul.feature.adhkar

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp

@Composable
internal fun CountingLayout(
    onTap: () -> Unit,
    text: @Composable (Modifier) -> Unit,
    counter: @Composable (Dp) -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tap by rememberUpdatedState(onTap)
    BoxWithConstraints(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { tap() } }) {
        val isWide = maxWidth > maxHeight
        val counterSize = (minOf(maxHeight, maxWidth) * COUNTER_SHARE)
            .coerceIn(dimensionResource(R.dimen.adhkar_counter_smallest), dimensionResource(R.dimen.adhkar_counter))
        val counterOfSize = @Composable { counter(counterSize) }
        if (isWide) SideBySide(text, counterOfSize, bottom) else Stacked(text, counterOfSize, bottom)
    }
}

@Composable
private fun SideBySide(
    text: @Composable (Modifier) -> Unit,
    counter: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        text(Modifier.weight(1f).fillMaxHeight())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { counter() }
            bottom()
        }
    }
}

@Composable
private fun Stacked(
    text: @Composable (Modifier) -> Unit,
    counter: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        text(Modifier.weight(1f))
        Spacer(Modifier.height(dimensionResource(R.dimen.adhkar_gap)))
        counter()
        bottom()
    }
}

private const val COUNTER_SHARE = 0.45f
