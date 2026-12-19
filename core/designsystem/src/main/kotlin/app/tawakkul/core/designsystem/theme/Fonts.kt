package app.tawakkul.core.designsystem.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.tawakkul.core.designsystem.R

private val RubikWeights = listOf(400, 500, 600, 700, 800)

@OptIn(ExperimentalTextApi::class)
val Rubik =
    FontFamily(
        RubikWeights.map { weight ->
            Font(
                resId = R.font.rubik,
                weight = FontWeight(weight),
                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
            )
        },
    )

val Amiri =
    FontFamily(
        Font(R.font.amiri_regular, FontWeight.Normal),
        Font(R.font.amiri_bold, FontWeight.Bold),
    )

internal fun rubik(size: Int, lineHeight: Int, weight: Int) = TextStyle(
    fontFamily = Rubik,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = FontWeight(weight),
)
