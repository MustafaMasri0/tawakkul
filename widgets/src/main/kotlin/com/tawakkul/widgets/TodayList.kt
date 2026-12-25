package com.tawakkul.widgets

import androidx.annotation.DimenRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceModifier
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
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
internal fun PrayerList(state: WidgetState.Ready, size: DpSize, kit: WidgetKit) {
    val side = kit.dp(R.dimen.widget_panel_side)
    Row(GlanceModifier.fillMaxSize().padding(side)) {
        ListSide(state, kit)
        Spacer(GlanceModifier.width(side))
        ListRows(state, size.width - side * 2 - side - kit.dp(R.dimen.widget_list_side), kit)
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
                CountdownText(state.countdown, texts[2], R.color.widget_on_primary, kit)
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
private fun ListRow(
    texts: RowTexts,
    width: Dp,
    look: RowLook,
    kit: WidgetKit,
    modifier: GlanceModifier = GlanceModifier,
) {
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
