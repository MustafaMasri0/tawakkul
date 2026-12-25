package com.tawakkul.widgets

import androidx.annotation.DimenRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.glance.GlanceModifier
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider

@Composable
internal fun TodayLayout(state: WidgetState, size: DpSize, kit: WidgetKit) {
    if (state !is WidgetState.Ready || kit.hasLargeText) {
        NextPrayerLayout(state, size, kit)
        return
    }
    Block(R.drawable.widget_panel, kit.color(R.color.widget_surface_container), GlanceModifier.fillMaxSize()) {
        when {
            size.height < kit.dp(R.dimen.widget_today_header_from) -> OneRow(state, size, kit)

            size.height >= kit.dp(R.dimen.widget_today_list_from_height) &&
                size.width >= kit.dp(R.dimen.widget_today_list_from_width) -> PrayerList(state, size, kit)

            size.width >= kit.dp(R.dimen.widget_today_big_from) -> Arcade(state, size, kit)

            else -> NarrowArcade(state, size, kit)
        }
    }
}

@Composable
private fun OneRow(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_panel_narrow)
    EvenCells(
        state = state,
        size = DpSize(size.width - side * 2, size.height - side * 2),
        kit = kit,
        modifier = GlanceModifier.fillMaxSize().padding(side),
    )
}

@Composable
private fun NarrowArcade(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_panel_narrow)
    val header = kit.dp(R.dimen.widget_header_height)
    Column(GlanceModifier.fillMaxSize().padding(side)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier.fillMaxWidth().height(header).padding(horizontal = side),
        ) {
            val color = kit.color(R.color.widget_on_surface_variant)
            val half = (size.width - side * 4) / 2
            val place = state.place(kit)
            WidgetText(
                text = place,
                size = kit.fit(Line(place, R.dimen.widget_text_label), half),
                color = color,
                modifier = GlanceModifier.defaultWeight(),
            )
            CountdownText(
                countdown = state.countdown,
                size = kit.fit(Line(state.countdown.text(kit), R.dimen.widget_text_label), half),
                color = kit.color(R.color.widget_on_surface),
                kit = kit,
            )
        }
        EvenCells(
            state = state,
            size = DpSize(size.width - side * 2, size.height - side * 2 - header),
            kit = kit,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
        )
    }
}

@Composable
private fun EvenCells(state: WidgetState.Ready, size: DpSize, kit: WidgetKit, modifier: GlanceModifier) {
    val gap = kit.dp(R.dimen.widget_gap)
    val cell = DpSize((size.width - gap * (state.prayers.size - 1)) / state.prayers.size, size.height)
    val texts = kit.cellTexts(state.prayers, cell)
    Row(modifier) {
        state.prayers.forEachIndexed { index, prayer ->
            if (index > 0) Spacer(GlanceModifier.width(gap))
            Cell(prayer, cell, texts, kit)
        }
    }
}

@Composable
private fun Arcade(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_panel_side)
    val top = kit.dp(R.dimen.widget_panel_top)
    val header = kit.dp(R.dimen.widget_header_height)
    val gap = kit.dp(R.dimen.widget_gap)
    val big = DpSize(kit.dp(R.dimen.widget_big_width), size.height - top - side - header)
    val others = state.prayers.filter { it.stage != Stage.Next }
    val cell = DpSize(
        width = (size.width - side * 2 - big.width - gap * others.size) / others.size,
        height = big.height - kit.dp(R.dimen.widget_cell_lower),
    )
    val texts = kit.cellTexts(others, cell)
    Column(GlanceModifier.fillMaxSize().padding(start = side, end = side, top = top, bottom = side)) {
        Header(state, size.width - side * 2, kit)
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
        ) {
            state.prayers.forEachIndexed { index, prayer ->
                if (index > 0) Spacer(GlanceModifier.width(gap))
                if (prayer.stage == Stage.Next) {
                    BigCell(prayer, state.countdown, big, kit)
                } else {
                    Cell(prayer, cell, texts, kit, GlanceModifier.height(cell.height))
                }
            }
        }
    }
}

@Composable
private fun Header(state: WidgetState.Ready, width: Dp, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_header_side)
    val half = (width - side * 2) / 2
    val place = state.place(kit)
    Row(GlanceModifier.fillMaxWidth().height(kit.dp(R.dimen.widget_header_height)).padding(horizontal = side)) {
        WidgetText(
            text = place,
            size = kit.fit(Line(place, R.dimen.widget_text_label), half),
            color = kit.color(R.color.widget_on_surface),
            modifier = GlanceModifier.defaultWeight(),
        )
        WidgetText(
            text = state.hijriDate,
            size = kit.fit(Line(state.hijriDate, R.dimen.widget_text_label), half),
            color = kit.color(R.color.widget_on_surface_variant),
            weight = FontWeight.Normal,
        )
    }
}

private data class CellTexts(val name: TextUnit, val time: TextUnit)

private fun WidgetKit.cellTexts(prayers: List<WidgetPrayer>, cell: DpSize): CellTexts {
    val width = cell.width - dp(R.dimen.widget_cell_side) * 2
    val sizes = prayers.map {
        fit(
            listOf(Line(it.name, R.dimen.widget_text_small), Line(it.time, R.dimen.widget_text_body)),
            width = width,
            height = cell.height - dp(R.dimen.widget_gap) * 2,
        )
    }
    return CellTexts(sizes.minBy { it.first().value }.first(), sizes.minBy { it.last().value }.last())
}

@Composable
private fun RowScope.Cell(
    prayer: WidgetPrayer,
    size: DpSize,
    texts: CellTexts,
    kit: WidgetKit,
    modifier: GlanceModifier = GlanceModifier.fillMaxHeight(),
) {
    val (fill, ink) = when (prayer.stage) {
        Stage.Passed -> R.color.widget_surface_container_highest to R.color.widget_on_surface_variant
        Stage.Next -> R.color.widget_primary to R.color.widget_on_primary
        Stage.Coming -> R.color.widget_secondary_container to R.color.widget_on_secondary_container
    }
    Arch(
        kit = kit,
        width = minOf(size.width, size.height),
        color = kit.color(fill),
        foot = R.drawable.widget_foot_small,
        modifier = modifier.defaultWeight(),
    ) {
        Stack(kit.dp(R.dimen.widget_cell_foot)) {
            WidgetText(prayer.name, texts.name, kit.color(ink))
            WidgetText(prayer.time, texts.time, kit.color(ink))
        }
    }
}

@Composable
private fun BigCell(prayer: WidgetPrayer, countdown: Countdown?, size: DpSize, kit: WidgetKit) {
    val color = kit.color(R.color.widget_on_primary)
    val foot = kit.dp(R.dimen.widget_cell_foot)
    val iqama = prayer.iqama?.let { kit.context.getString(R.string.widget_iqama_at, it) }
    val texts = kit.fit(
        listOfNotNull(
            Line(prayer.name, R.dimen.widget_text_label),
            Line(prayer.time, R.dimen.widget_text_medium),
            Line(countdown.text(kit), R.dimen.widget_text_small),
            iqama?.let { Line(it, R.dimen.widget_text_small) },
        ),
        width = size.width - kit.dp(R.dimen.widget_gap) * 2,
        height = size.height - foot - kit.dp(R.dimen.widget_big_top),
    )
    Arch(
        kit = kit,
        width = size.width,
        color = kit.color(R.color.widget_primary),
        foot = R.drawable.widget_foot_small,
        modifier = GlanceModifier.width(size.width).height(size.height),
    ) {
        Stack(foot) {
            WidgetText(prayer.name, texts[0], color)
            WidgetText(prayer.time, texts[1], color)
            if (countdown != null) CountdownText(countdown, texts[2], color, kit)
            if (iqama != null) WidgetText(iqama, texts[IQAMA_LINE], color)
        }
    }
}

@Composable
private fun Stack(foot: Dp, content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.Bottom,
        modifier = GlanceModifier.fillMaxSize().padding(bottom = foot),
    ) { content() }
}

@Composable
private fun PrayerList(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_panel_side)
    Row(GlanceModifier.fillMaxSize().padding(side)) {
        ListSide(state, kit)
        Spacer(GlanceModifier.width(side))
        ListRows(state, size.width - side * 3 - kit.dp(R.dimen.widget_list_side), kit)
    }
}

@Composable
private fun ListSide(state: WidgetState.Ready, kit: WidgetKit) {
    val width = kit.dp(R.dimen.widget_list_side)
    val side = kit.dp(R.dimen.widget_header_side)
    val room = width - side
    val place = state.place(kit)
    val color = kit.color(R.color.widget_on_primary)
    val texts = kit.fit(
        listOf(
            Line(state.next.name, R.dimen.widget_text_body),
            Line(state.next.time, R.dimen.widget_text_large),
            Line(state.countdown.text(kit), R.dimen.widget_text_small),
        ),
        width = width - kit.dp(R.dimen.widget_gap) * 2,
    )
    Column(GlanceModifier.width(width).fillMaxHeight()) {
        Column(GlanceModifier.fillMaxWidth().defaultWeight().padding(start = side, top = kit.dp(R.dimen.widget_gap))) {
            WidgetText(
                text = place,
                size = kit.fit(Line(place, R.dimen.widget_text_label), room),
                color = kit.color(R.color.widget_on_surface),
            )
            WidgetText(
                text = state.hijriDate,
                size = kit.fit(Line(state.hijriDate, R.dimen.widget_text_label), room),
                color = kit.color(R.color.widget_on_surface_variant),
                weight = FontWeight.Normal,
            )
        }
        Arch(
            kit = kit,
            width = width,
            color = kit.color(R.color.widget_primary),
            modifier = GlanceModifier.fillMaxWidth().height(kit.dp(R.dimen.widget_list_arch)),
        ) {
            Stack(kit.dp(R.dimen.widget_list_arch_foot)) {
                WidgetText(state.next.name, texts[0], color)
                WidgetText(state.next.time, texts[1], color)
                CountdownText(state.countdown, texts[2], color, kit)
            }
        }
    }
}

@Composable
private fun ListRows(state: WidgetState.Ready, width: Dp, kit: WidgetKit) {
    val header = RowTexts(
        name = "",
        adhan = kit.context.getString(R.string.widget_adhan),
        iqama = kit.context.getString(R.string.widget_iqama).takeIf { state.showsIqama },
    )
    val quiet = kit.color(R.color.widget_on_surface_variant)
    Column(GlanceModifier.width(width).fillMaxHeight()) {
        ListRow(
            texts = header,
            width = width,
            look = RowLook(quiet, FontWeight.Medium, R.dimen.widget_text_small),
            kit = kit,
            modifier = GlanceModifier.fillMaxWidth().height(kit.dp(R.dimen.widget_list_header)),
        )
        val rows = state.prayers.take(1) + state.sunrise + state.prayers.drop(1)
        rows.forEach { prayer ->
            val iqama = prayer.khutbah ?: prayer.iqama ?: kit.context.getString(R.string.widget_no_iqama)
            val texts = RowTexts(prayer.name, prayer.time, iqama.takeIf { state.showsIqama })
            val row = GlanceModifier.fillMaxWidth().defaultWeight()
            when (prayer.stage) {
                Stage.Passed -> ListRow(texts, width, RowLook(quiet), kit, row)

                Stage.Coming -> ListRow(texts, width, RowLook(kit.color(R.color.widget_on_surface)), kit, row)

                Stage.Next -> Block(R.drawable.widget_row, kit.color(R.color.widget_primary_container), row) {
                    val look = RowLook(kit.color(R.color.widget_on_primary_container), FontWeight.Medium)
                    ListRow(texts, width, look, kit, GlanceModifier.fillMaxSize())
                }
            }
        }
    }
}

private data class RowTexts(val name: String, val adhan: String, val iqama: String?)

private data class RowLook(
    val color: ColorProvider,
    val weight: FontWeight = FontWeight.Normal,
    @param:DimenRes val size: Int = R.dimen.widget_text_row,
)

@Composable
private fun ListRow(texts: RowTexts, width: Dp, look: RowLook, kit: WidgetKit, modifier: GlanceModifier) {
    val side = kit.dp(R.dimen.widget_header_side)
    val column = kit.dp(R.dimen.widget_list_time)
    val columns = listOfNotNull(texts.adhan, texts.iqama)
    Row(modifier.padding(horizontal = side), verticalAlignment = Alignment.CenterVertically) {
        WidgetText(
            text = texts.name,
            size = kit.fit(Line(texts.name, look.size), width - side * 2 - column * columns.size),
            color = look.color,
            modifier = GlanceModifier.defaultWeight(),
            weight = look.weight,
        )
        columns.forEach { text ->
            Box(GlanceModifier.width(column), contentAlignment = Alignment.CenterEnd) {
                WidgetText(text, kit.fit(Line(text, look.size), column), look.color, weight = look.weight)
            }
        }
    }
}

private const val IQAMA_LINE = 3
