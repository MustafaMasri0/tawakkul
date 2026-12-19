package app.tawakkul.core.designsystem.theme

import androidx.compose.ui.graphics.Color

internal val LightPageColors =
    PageColors(
        paper = Color(0xFFFFFEFB),
        ink = Color(0xFF1B1B1B),
        frame = Color(0xFF5C6470),
        verseFocus = Color(0xFFD5E3FF),
        highlights =
            HighlightColors(
                sky = Color(0xFFD5E3FF),
                terracotta = Color(0xFFFFDBD0),
                sage = Color(0xFFC3EFAD),
                saffron = Color(0xFFFFDEA0),
                rose = Color(0xFFFFD9E2),
            ),
        tajweed =
            TajweedColors(
                red = Color(0xFFD02029),
                green = Color(0xFF007C34),
                blue = Color(0xFF3262DB),
                gray = Color(0xFF656B71),
                orange = Color(0xFFA75400),
            ),
    )

internal val SepiaPageColors =
    PageColors(
        paper = Color(0xFFF3E9D2),
        ink = Color(0xFF33291C),
        frame = Color(0xFF6E5E45),
        verseFocus = Color(0xFFB9D3FF),
        highlights =
            HighlightColors(
                sky = Color(0xFFB9D3FF),
                terracotta = Color(0xFFFFC4B1),
                sage = Color(0xFFAEDF97),
                saffron = Color(0xFFF9CB6A),
                rose = Color(0xFFFFC1D2),
            ),
        tajweed =
            TajweedColors(
                red = Color(0xFFC51523),
                green = Color(0xFF007330),
                blue = Color(0xFF285AD3),
                gray = Color(0xFF5E6469),
                orange = Color(0xFF9C4E00),
            ),
    )

internal val NightPageColors =
    PageColors(
        paper = Color(0xFF000000),
        ink = Color(0xFFDCD6C8),
        frame = Color(0xFF9AA3AE),
        verseFocus = Color(0xFF2D486D),
        highlights =
            HighlightColors(
                sky = Color(0xFF2D486D),
                terracotta = Color(0xFF6C3927),
                sage = Color(0xFF314E26),
                saffron = Color(0xFF5B4308),
                rose = Color(0xFF6A3748),
            ),
        tajweed =
            TajweedColors(
                red = Color(0xFFFF928B),
                green = Color(0xFF54C76D),
                blue = Color(0xFF95AEFF),
                gray = Color(0xFFABB1B7),
                orange = Color(0xFFFF9645),
            ),
    )
