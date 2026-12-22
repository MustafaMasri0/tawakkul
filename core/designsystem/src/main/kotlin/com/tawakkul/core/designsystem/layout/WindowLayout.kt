package com.tawakkul.core.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

enum class WindowLayout { Compact, BottomSheet, SidePanel }

@Composable
fun windowLayout(): WindowLayout = windowLayoutFor(LocalWindowInfo.current.containerDpSize)

fun windowLayoutFor(window: DpSize): WindowLayout = when {
    window.width < MEDIUM_WIDTH || window.height < MEDIUM_HEIGHT -> WindowLayout.Compact
    window.width >= EXPANDED_WIDTH && window.width > window.height -> WindowLayout.SidePanel
    else -> WindowLayout.BottomSheet
}

private val MEDIUM_WIDTH = 600.dp
private val EXPANDED_WIDTH = 840.dp
private val MEDIUM_HEIGHT = 480.dp
