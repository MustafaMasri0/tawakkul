import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TOKENS = ROOT / "design/tokens/color-type-tokens.json"
OUT = ROOT / "core/designsystem/src/main/kotlin/com/tawakkul/core/designsystem/theme"

ROLES = [
    "primary", "onPrimary", "primaryContainer", "onPrimaryContainer",
    "inversePrimary",
    "secondary", "onSecondary", "secondaryContainer", "onSecondaryContainer",
    "tertiary", "onTertiary", "tertiaryContainer", "onTertiaryContainer",
    "background", "onBackground", "surface", "onSurface",
    "surfaceVariant", "onSurfaceVariant",
    "inverseSurface", "inverseOnSurface",
    "error", "onError", "errorContainer", "onErrorContainer",
    "outline", "outlineVariant", "scrim",
    "surfaceBright", "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest",
    "surfaceContainerLow", "surfaceContainerLowest", "surfaceDim",
]

SCHEMES = {
    "LightScheme": ("light", None, "lightColorScheme"),
    "DarkScheme": ("dark", None, "darkColorScheme"),
    "LightMediumContrastScheme": ("lightMedium", None, "lightColorScheme"),
    "DarkMediumContrastScheme": ("darkMedium", None, "darkColorScheme"),
    "LightHighContrastScheme": ("lightHigh", None, "lightColorScheme"),
    "DarkHighContrastScheme": ("darkHigh", None, "darkColorScheme"),
    "SepiaScheme": ("light", "sepiaReaderOverrides", "lightColorScheme"),
    "NightScheme": ("dark", "nightReaderOverrides", "darkColorScheme"),
}

WIDGETS = ROOT / "widgets/src/main/res"

WIDGET_ROLES = {
    "primary": "primary", "on_primary": "onPrimary",
    "primary_container": "primaryContainer", "on_primary_container": "onPrimaryContainer",
    "secondary_container": "secondaryContainer", "on_secondary_container": "onSecondaryContainer",
    "surface_container": "surfaceContainer", "surface_container_highest": "surfaceContainerHighest",
    "on_surface": "onSurface", "on_surface_variant": "onSurfaceVariant",
}

PAGE_MODES = {"Light": "light", "Sepia": "sepia", "Night": "night"}


def color(hex_value):
    return "Color(0xFF" + hex_value.lstrip("#").upper() + ")"


def scheme_block(name, tokens):
    base_key, override_key, builder = SCHEMES[name]
    values = dict(tokens["scheme"][base_key])
    if override_key:
        values.update(tokens["scheme"][override_key])
    lines = [f"internal val {name} = {builder}("]
    for role in ROLES:
        lines.append(f"    {role} = {color(values[role])},")
    lines.append(")")
    return "\n".join(lines)


def page_block(mode, key, tokens):
    page = tokens["mushafPage"][key]
    hl = tokens["highlights"]
    tj = tokens["tajweedToneMap"]
    return "\n".join([
        f"internal val {mode}PageColors = PageColors(",
        f"    paper = {color(page['paper'])},",
        f"    ink = {color(page['ink'])},",
        f"    frame = {color(page['frame'])},",
        f"    verseFocus = {color(tokens['verseFocus'][key])},",
        "    highlights = HighlightColors(",
        *[f"        {n} = {color(v[key])}," for n, v in hl.items()],
        "    ),",
        "    tajweed = TajweedColors(",
        *[f"        {n} = {color(v[key])}," for n, v in tj.items()],
        "    ),",
        ")",
    ])


def typography_block(name, scale):
    lines = [f"internal val {name} = Typography("]
    for style, v in scale.items():
        lines.append(f"    {style} = rubik({v['size']}, {v['line']}, {v['weight']}),")
    lines.append(")")
    return "\n".join(lines)


def reading_block(styles):
    lines = ["object ReadingTypography {"]
    for name, v in styles.items():
        style = name.split(" ")[0]
        lines.append(f"    val {style} = {v['font'].lower()}({v['size']}, {v['line']}, {v['weight']})")
    lines.append("}")
    return "\n".join(lines)


def widget_colors(scheme):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for name, role in WIDGET_ROLES.items():
        lines.append(f'    <color name="widget_{name}">#{scheme[role].lstrip("#").upper()}</color>')
    lines.append("</resources>")
    return "\n".join(lines) + "\n"


def main():
    tokens = json.loads(TOKENS.read_text())
    header = "package com.tawakkul.core.designsystem.theme\n\n"
    schemes = (
        header
        + "import androidx.compose.material3.darkColorScheme\n"
        + "import androidx.compose.material3.lightColorScheme\n"
        + "import androidx.compose.ui.graphics.Color\n\n"
        + "\n\n".join(scheme_block(n, tokens) for n in SCHEMES)
        + "\n"
    )
    pages = (
        header
        + "import androidx.compose.ui.graphics.Color\n\n"
        + "\n\n".join(page_block(m, k, tokens) for m, k in PAGE_MODES.items())
        + "\n"
    )
    typography = (
        header
        + "import androidx.compose.material3.Typography\n\n"
        + typography_block("LatinTypography", tokens["typeScale"]["latin"])
        + "\n\n"
        + typography_block("ArabicTypography", tokens["typeScale"]["arabic"])
        + "\n\n"
        + reading_block(tokens["typeScale"]["reading"])
        + "\n"
    )
    (OUT / "TypographyTokens.kt").write_text(typography)
    (OUT / "ColorSchemes.kt").write_text(schemes)
    (OUT / "PageColorTokens.kt").write_text(pages)
    for folder, scheme in {"values": "light", "values-night": "dark"}.items():
        (WIDGETS / folder).mkdir(parents=True, exist_ok=True)
        (WIDGETS / folder / "colors.xml").write_text(widget_colors(tokens["scheme"][scheme]))
    sys.stdout.write("Generated from " + tokens["version"] + "\n")


if __name__ == "__main__":
    main()
