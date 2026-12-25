package com.tawakkul.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.tawakkul.core.designsystem.R as DesignR

@Composable
internal fun NextPrayerLayout(state: WidgetState, size: DpSize, kit: WidgetKit) {
    val isWide = size.width >= kit.dp(R.dimen.widget_next_wide_from)
    val isTall = size.height >= kit.dp(R.dimen.widget_next_tall_from)
    when (state) {
        WidgetState.NoCity -> when {
            isTall && !isWide -> ArchFrame(size, kit) { NoCityStack(size.insideArch(kit), kit) }
            isWide && !isTall -> GateFrame(size, kit) { NoCityRow(size, kit) }
            else -> GateFrame(size, kit) { NoCityStack(size, kit, showsIcon = isTall) }
        }

        is WidgetState.Ready -> when {
            isTall && !isWide -> ArchFrame(size, kit) { NextStack(state, size.insideArch(kit), kit, HeroLines) }
            isWide && !isTall -> GateFrame(size, kit) { NextRow(state, size, kit) }
            isTall -> GateFrame(size, kit) { NextStack(state, size, kit, HeroLines) }
            else -> GateFrame(size, kit) { NextStack(state, size, kit, SmallLines) }
        }
    }
}

private fun DpSize.insideArch(kit: WidgetKit) =
    DpSize(width, height - kit.dp(R.dimen.widget_arch_foot) - width / ARCH_TOP_SHARE)

@Composable
private fun ArchFrame(size: DpSize, kit: WidgetKit, content: @Composable () -> Unit) {
    Arch(kit, minOf(size.width, size.height), kit.color(R.color.widget_primary), GlanceModifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.Bottom,
            modifier = GlanceModifier.fillMaxSize().padding(bottom = kit.dp(R.dimen.widget_arch_foot)),
        ) { content() }
    }
}

@Composable
private fun GateFrame(size: DpSize, kit: WidgetKit, content: @Composable () -> Unit) {
    val isTall = size.height >= kit.dp(R.dimen.widget_next_tall_from)
    Block(
        shape = if (isTall) R.drawable.widget_gate else R.drawable.widget_wide,
        color = kit.color(R.color.widget_primary),
        modifier = GlanceModifier.fillMaxSize(),
    ) { content() }
}

private class StackLines(val name: Int, val time: Int, val countdown: Int)

private val HeroLines = StackLines(R.dimen.widget_text_title, R.dimen.widget_text_hero, R.dimen.widget_text_body)
private val SmallLines = StackLines(R.dimen.widget_text_label, R.dimen.widget_text_large, R.dimen.widget_text_label)

@Composable
private fun NextStack(state: WidgetState.Ready, size: DpSize, kit: WidgetKit, lines: StackLines) {
    val color = kit.color(R.color.widget_on_primary)
    val (name, time, countdown) = kit.fit(
        listOf(
            Line(state.next.name, lines.name),
            Line(state.next.time, lines.time),
            Line(state.countdown.text(kit), lines.countdown),
        ),
        width = size.width - kit.dp(R.dimen.widget_side) * 2,
        height = size.height - kit.dp(R.dimen.widget_gate_side) * 2,
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WidgetText(state.next.name, name, color)
        WidgetText(state.next.time, time, color)
        CountdownText(state.countdown, countdown, R.color.widget_on_primary, kit)
    }
}

@Composable
private fun NextRow(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val color = kit.color(R.color.widget_on_primary)
    val side = kit.dp(R.dimen.widget_wide_side)
    val height = size.height - kit.dp(R.dimen.widget_gate_side) * 2
    val half = (size.width - side * 2) / 2
    val (name, countdown) = kit.fit(
        listOf(
            Line(state.next.name, R.dimen.widget_text_title),
            Line(state.countdown.text(kit), R.dimen.widget_text_body),
        ),
        width = half,
        height = height,
    )
    val time = kit.fit(listOf(Line(state.next.time, R.dimen.widget_text_wide_time)), half, height).single()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = side),
    ) {
        Column(GlanceModifier.defaultWeight()) {
            WidgetText(state.next.name, name, color)
            if (state.countdown != null) CountdownText(state.countdown, countdown, R.color.widget_on_primary, kit)
        }
        WidgetText(state.next.time, time, color)
    }
}

@Composable
internal fun NoCityStack(size: DpSize, kit: WidgetKit, showsIcon: Boolean = true) {
    val color = kit.color(R.color.widget_on_primary)
    val (title, reason) = noCitySizes(if (showsIcon) size.belowIcon(kit) else size, kit)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (showsIcon) {
            LocationIcon(kit)
            Spacer(GlanceModifier.height(kit.dp(R.dimen.widget_icon_gap)))
        }
        WidgetText(kit.context.getString(R.string.widget_no_city), title, color)
        WidgetText(kit.context.getString(R.string.widget_no_city_reason), reason, color)
    }
}

@Composable
private fun NoCityRow(size: DpSize, kit: WidgetKit) {
    val color = kit.color(R.color.widget_on_primary)
    val (title, reason) = noCitySizes(size, kit)
    Row(verticalAlignment = Alignment.CenterVertically) {
        LocationIcon(kit)
        Spacer(GlanceModifier.width(kit.dp(R.dimen.widget_side)))
        Column {
            WidgetText(kit.context.getString(R.string.widget_no_city), title, color)
            WidgetText(kit.context.getString(R.string.widget_no_city_reason), reason, color)
        }
    }
}

private fun DpSize.belowIcon(kit: WidgetKit) =
    DpSize(width, height - kit.dp(R.dimen.widget_icon) - kit.dp(R.dimen.widget_icon_gap))

private fun noCitySizes(size: DpSize, kit: WidgetKit) = kit.fit(
    listOf(
        Line(kit.context.getString(R.string.widget_no_city), R.dimen.widget_text_title),
        Line(kit.context.getString(R.string.widget_no_city_reason), R.dimen.widget_text_label),
    ),
    width = size.width - kit.dp(R.dimen.widget_side) * 2,
    height = size.height - kit.dp(R.dimen.widget_gate_side) * 2,
)

@Composable
private fun LocationIcon(kit: WidgetKit) {
    Image(
        provider = ImageProvider(DesignR.drawable.designsystem_ic_location_on),
        contentDescription = null,
        colorFilter = ColorFilter.tint(kit.color(R.color.widget_on_primary)),
        modifier = GlanceModifier.size(kit.dp(R.dimen.widget_icon)),
    )
}

private const val ARCH_TOP_SHARE = 6
