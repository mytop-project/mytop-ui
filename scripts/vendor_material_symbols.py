#!/usr/bin/env python3
"""Regenerates components/src/commonMain/kotlin/dev/droidtop/ui/icons/MaterialSymbols.kt (tracker #1002, Mech's C57).

Material icons are not published for the Linux and Windows native targets, so the glyphs the Settings renderer and
Gaming screens draw are vendored as vector path data from Google's Material Symbols (Outlined, weight 400, 24 px;
Apache-2.0, https://github.com/google/material-design-icons). Run by hand when a glyph is added; the result is committed.

    python3 -I scripts/vendor_material_symbols.py DOWNLOAD_DIR

DOWNLOAD_DIR must be new or empty: the SVGs land there and are only read as data (their `d` attribute), never run.
Standard library only. The glyph meanings (which CatalogIcon and which plugin facet name draws which symbol) are the
tables below; OniiDroid's own mapping to Material Icons (gaming-ui/.../CatalogGlyph.kt) is where they come from.
"""

import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "components/src/commonMain/kotlin/dev/droidtop/ui/icons/MaterialSymbols.kt"
SOURCE = "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/{n}/materialsymbolsoutlined/{n}_24px.svg"

# The renderer's own pieces (page header, notices), by role.
UI = {
    "chevron": "chevron_right",
    "more": "more_horiz",
    "info": "info",
    "warning": "warning",
    "report": "report",
    "search": "search",
    # Status marks (StatusGlyph, UiGlyphs.status): attention, error, signed in, signed out, synced, offline.
    "attention": "error",
    "signed_in": "check_circle",
    "signed_out": "no_accounts",
    "synced": "cloud_done",
    "offline": "cloud_off",
    # Job icons (JobIconGlyph, UiGlyphs.job): install, verify, scan, work (download, upload, update and sync are above).
    "install": "install_mobile",
    "verify": "fact_check",
    "scan": "find_in_page",
    "work": "hourglass_top",
    "job_update": "system_update",
    "job_sync": "sync",
    "job_download": "download",
    "job_upload": "upload",
}

# CatalogIcon -> symbol (from CatalogGlyph.kt: CatalogIcon.glyph()).
CATALOG_ICON = {
    "GLOBAL": "public", "MODES": "swap_horiz", "DATA": "save", "HOME_ROLE": "home", "GAMING": "sports_esports",
    "DESKTOP": "desktop_windows", "STANDARD": "apps", "LIBRARY": "videogame_asset", "SCRAPER": "image",
    "CONSOLE_SYSTEMS": "dashboard", "GAME_FOLDERS": "folder", "PLATFORMS": "category", "ORPHANED_MEDIA": "delete_sweep",
    "WINDOWS_GAMES": "laptop_windows", "CONTAINERS": "dns", "ENGINEHOST": "memory", "APPEARANCE": "palette", "THEME": "palette",
    "SCREENSAVER": "wallpaper", "INPUT": "gamepad", "CONTROLLER": "gamepad", "KEYBOARD": "keyboard", "DISPLAY": "tv",
    "SYSTEM_UPDATES": "system_update", "ANDROID_SETTINGS": "android", "INTEGRATIONS": "extension", "SEARCH": "search",
    "SOCIAL": "group", "DOWNLOADS": "download",
}

# Plugin facet icon names (docs/plugin-api.md 1.10, Facet.ICONS) -> symbol.
FACET = {
    "add": "add", "app": "apps", "battery": "battery_full", "bluetooth": "bluetooth", "check": "check", "clipboard": "content_paste",
    "close": "close", "cloud": "cloud", "download": "download", "error": "error", "file": "draft", "folder": "folder",
    "info": "info", "lock": "lock", "mic": "mic", "network": "lan", "next": "skip_next", "notification": "notifications",
    "open": "open_in_new", "pause": "pause", "play": "play_arrow", "previous": "skip_previous", "remove": "remove",
    "search": "search", "send": "send", "settings": "settings", "share": "share", "star": "star", "stop": "stop",
    "sync": "sync", "terminal": "terminal", "unlock": "lock_open", "upload": "upload", "volume": "volume_up",
    "vpn": "vpn_key", "warning": "warning", "wifi": "wifi", "window": "web_asset",
}


def camel(symbol: str) -> str:
    return "".join(part.capitalize() for part in symbol.split("_"))


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__, file=sys.stderr)
        return 2
    download = Path(sys.argv[1])
    if download.exists() and any(download.iterdir()):
        raise SystemExit(f"{download} is not empty: use a new directory")
    download.mkdir(parents=True, exist_ok=True)
    names = sorted({*UI.values(), *CATALOG_ICON.values(), *FACET.values()})
    paths: dict[str, str] = {}
    for name in names:
        target = download / f"{name}.svg"
        with urllib.request.urlopen(SOURCE.format(n=name), timeout=30) as response:
            target.write_bytes(response.read())
        found = re.findall(r'\sd="([^"]+)"', target.read_text(encoding="utf-8"))
        if not found:
            raise SystemExit(f"No path data in {name}.svg")
        paths[name] = " ".join(found)

    lines = [
        "package dev.droidtop.ui.icons",
        "",
        "import androidx.compose.ui.graphics.Color",
        "import androidx.compose.ui.graphics.SolidColor",
        "import androidx.compose.ui.graphics.vector.ImageVector",
        "import androidx.compose.ui.graphics.vector.addPathNodes",
        "import androidx.compose.ui.unit.dp",
        "import dev.droidtop.library.settings.CatalogIcon",
        "",
        "// GENERATED by scripts/vendor_material_symbols.py: do not edit by hand.",
        "// Glyph paths are Google's Material Symbols (Outlined, weight 400, 24 px), Apache License 2.0,",
        "// https://github.com/google/material-design-icons. Material icons are not published for the Linux and Windows",
        "// native targets, so the glyphs the Settings renderer and Gaming screens draw are vendored here (tracker #1002).",
        "",
        "/** The vendored Material Symbols, by name; `null` for a name that is not vendored. */",
        "object MaterialSymbols {",
        "    /** One symbol by its Material Symbols name (`sports_esports`). */",
        "    fun named(symbol: String): ImageVector? = PATHS[symbol]?.let { cache.getOrPut(symbol) { build(symbol, it) } }",
        "",
        "    /** The glyph for a catalog entry's [CatalogIcon]. */",
        "    fun glyph(icon: CatalogIcon): ImageVector? = CATALOG_ICON[icon.name]?.let(::named)",
        "",
        "    /** The glyph for a plugin facet's icon name (docs/plugin-api.md, \"Icons are names\"). */",
        "    fun facet(name: String?): ImageVector? = name?.let { FACET[it] }?.let(::named)",
        "",
        "    /** The page chevron, the overflow dots and the notice tones, by role. */",
        "    val chevron: ImageVector get() = named(\"chevron_right\")!!",
        "    val more: ImageVector get() = named(\"more_horiz\")!!",
        "    val info: ImageVector get() = named(\"info\")!!",
        "    val warning: ImageVector get() = named(\"warning\")!!",
        "    val report: ImageVector get() = named(\"report\")!!",
        "",
        "    private val cache = HashMap<String, ImageVector>()",
        "",
        "    // Symbols are drawn on a 960 x 960 canvas whose y runs from -960 to 0: the group moves it into view.",
        "    private fun build(name: String, data: String): ImageVector =",
        "        ImageVector.Builder(name, 24.dp, 24.dp, 960f, 960f)",
        "            .addGroup(translationY = 960f)",
        "            .addPath(addPathNodes(data), fill = SolidColor(Color.Black))",
        "            .clearGroup()",
        "            .build()",
        "",
        "    private val CATALOG_ICON = mapOf(",
        *[f'        "{k}" to "{v}",' for k, v in sorted(CATALOG_ICON.items())],
        "    )",
        "",
        "    private val FACET = mapOf(",
        *[f'        "{k}" to "{v}",' for k, v in sorted(FACET.items())],
        "    )",
        "",
        "    private val PATHS = mapOf(",
        *[f'        "{name}" to "{paths[name]}",' for name in names],
        "    )",
        "}",
        "",
    ]
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"Wrote {OUT.relative_to(ROOT)}: {len(names)} symbols")
    return 0


if __name__ == "__main__":
    sys.exit(main())
