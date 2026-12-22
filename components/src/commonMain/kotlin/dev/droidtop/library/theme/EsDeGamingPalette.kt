package dev.droidtop.library.theme

import dev.droidtop.lib.ui.tokens.DeclaredGamingTheme
import dev.droidtop.lib.ui.tokens.ThemePalette
import dev.droidtop.lib.ui.tokens.buildGamingThemePalette
import dev.droidtop.lib.ui.tokens.defaultGamingPalette
import dev.droidtop.notices.ColorMath

private val GROUND_VARIABLES = listOf("backgroundColor", "systemBackgroundColor")
private val TITLE_TYPES = setOf("text", "textlist", "gamelistinfo")

/**
 * The palette for [theme] in the appearance asked for: null [light] is the theme as it is. A theme whose ground is
 * the other appearance's (no colour scheme of it matched, or an explicit theme color scheme) keeps its accent and fonts over the built-in
 * own ground for [light], and its text colours, written for the other ground, are derived again; its texture is
 * left out (docs/SPEC.md 7k, "Light and dark").
 */
fun mapEsDeGamingPalette(
    theme: EsDeTheme?,
    light: Boolean? = null,
    isFile: (String) -> Boolean = { false },
): ThemePalette {
    if (theme == null) return defaultGamingPalette(light == true)
    val declared = readEsDeGamingPalette(theme, isFile)
    if (!declared.any) return defaultGamingPalette(light == true)
    val built = buildGamingThemePalette(declared)
    if (light == null || built.isLight == light) return built
    return buildGamingThemePalette(
        DeclaredGamingTheme(
            ground = defaultGamingPalette(light).ground,
            accent = declared.accent,
            bodyFont = declared.bodyFont,
            displayFont = declared.displayFont,
        ),
    )
}

/**
 * The colour scheme to load a theme with when the person chose none (docs/SPEC.md 7k, "Light and dark"): the first
 * of [schemes] (capabilities.xml order) whose declared palette has the ground of the appearance asked for ([light]),
 * or null when the theme declares one scheme or none, or none of its schemes matches. Null means "the theme's first
 * scheme", whose palette [mapEsDeGamingPalette] then derives for the appearance. [paletteFor] parses the theme with
 * one scheme and maps it ([mapEsDeGamingPalette] with no appearance), or answers null when that parse fails; it is
 * asked once per scheme, in order, until one matches, so a host caches the answer per theme and appearance. A
 * scheme the person chose wins over this and is not asked here.
 */
fun esDeColorSchemeForAppearance(
    schemes: List<String>,
    light: Boolean,
    paletteFor: (scheme: String) -> ThemePalette?,
): String? {
    if (schemes.size <= 1) return null
    return schemes.firstOrNull { scheme ->
        paletteFor(scheme)?.let { it.declared && it.isLight == light } == true
    }
}

internal fun readEsDeGamingPalette(theme: EsDeTheme, isFile: (String) -> Boolean): DeclaredGamingTheme {
    fun EsDeThemeElement.existingPathOrNull(name: String): String? =
        valueOrNull<EsDeThemeValue.Path>(name)?.takeIf { it.exists(isFile) }?.resolved

    val d = DeclaredGamingTheme()
    val ordered = listOfNotNull(theme.views["system"], theme.views["all"], theme.views["gamelist"])
    val elements = ordered.flatMap { it.elements.values }
    val systemElements = listOfNotNull(theme.views["system"], theme.views["all"]).flatMap { it.elements.values }
    val ofType = { type: String -> elements.filter { it.type == type } }
    val systemOfType = { type: String -> systemElements.filter { it.type == type } }

    // Ground and texture.
    val named = elements.firstOrNull { it.type == "image" && it.key.contains("background", ignoreCase = true) && opaqueColor(it, "color") != null }
    val covering = elements
        .filter { it.type == "image" && covers(it) && opaqueColor(it, "color") != null }
        .minByOrNull { it.floatOrNull("zIndex") ?: 30f }
    val groundElement = named ?: covering
    d.ground = groundElement?.let { opaqueColor(it, "color") }
        ?: GROUND_VARIABLES.firstNotNullOfOrNull { name -> theme.variables[name]?.let { parseVariableColor(it) } }
    d.texturePath = elements
        .firstOrNull { it.type == "image" && it.key.contains("background", ignoreCase = true) && it.boolOrNull("tile") == true }
        ?.existingPathOrNull("path")

    // Text drawn straight on the ground, then the help row's, then a list's.
    d.primary = firstColor(
        systemOfType("clock").map { it.colorArgb("color") } +
            systemOfType("systemstatus").map { it.colorArgb("color") } +
            systemOfType("carousel").map { it.colorArgb("textColor") } +
            systemOfType("text").map { it.colorArgb("color") } +
            ofType("helpsystem").map { it.colorArgb("textColor") } +
            ofType("textlist").map { it.colorArgb("primaryColor") } +
            ofType("text").map { it.colorArgb("color") },
    )
    d.secondary = firstColor(ofType("helpsystem").map { it.colorArgb("textColor") })
    d.surface = firstColor(ofType("helpsystem").map { it.colorArgb("backgroundColor") })

    // The first declared colour with real chroma.
    val accentCandidates = ofType("helpsystem").map { it.colorArgb("iconColor") } +
        ofType("textlist").flatMap { listOf(it.colorArgb("selectedColor"), it.colorArgb("selectorColor")) } +
        ofType("carousel").flatMap { listOf(it.colorArgb("color"), it.colorArgb("textColor")) } +
        ofType("clock").map { it.colorArgb("color") } +
        ofType("text").map { it.colorArgb("color") } +
        ofType("image").map { it.colorArgb("color") }
    d.accent = accentCandidates.firstOrNull { it != null && ColorMath.saturation(it) >= CHROMA_FLOOR && ColorMath.alpha(it) >= 0x80 }

    // Typefaces.
    d.bodyFont = (ofType("helpsystem") + systemOfType("clock") + systemOfType("systemstatus") + ofType("text") + ofType("carousel"))
        .firstNotNullOfOrNull { it.existingPathOrNull("fontPath") }
    d.displayFont = (ofType("carousel") + elements.filter { it.type in TITLE_TYPES })
        .firstNotNullOfOrNull { it.existingPathOrNull("fontPath") } ?: d.bodyFont
    return d
}

private const val CHROMA_FLOOR = 0.35

/** A declared colour as ARGB, null when unset or fully transparent. */
private fun EsDeThemeElement.colorArgb(name: String): Int? {
    val packed = (this as EsDeThemeElement?).colorOrNull(name) ?: return null
    val argb = rgbaToArgb(packed)
    return if (ColorMath.alpha(argb) == 0) null else argb
}

private fun opaqueColor(element: EsDeThemeElement, name: String): Int? =
    element.colorArgb(name)?.takeIf { ColorMath.alpha(it) == 0xFF }

private fun firstColor(list: List<Int?>): Int? = list.firstOrNull { it != null }

private fun rgbaToArgb(rgba: Long): Int =
    (((rgba ushr 8) and 0xFFFFFF).toInt()) or ((rgba and 0xFF).toInt() shl 24)

/** A variable's own value (6 or 8 hex digits, RRGGBB[AA]) as ARGB, null when it is not a colour. */
private fun parseVariableColor(raw: String): Int? {
    val hex = raw.trim().removePrefix("#")
    if (hex.length != 6 && hex.length != 8) return null
    val value = hex.toLongOrNull(16) ?: return null
    return if (hex.length == 6) (0xFF000000.toInt() or value.toInt()) else rgbaToArgb(value)
}

/** An image that fills the screen: its box reaches both edges. */
private fun covers(element: EsDeThemeElement): Boolean {
    val size = element.valueOrNull<EsDeThemeValue.Pair>("size") ?: return false
    val pos = element.valueOrNull<EsDeThemeValue.Pair>("pos") ?: EsDeThemeValue.Pair(0f, 0f)
    val origin = element.valueOrNull<EsDeThemeValue.Pair>("origin") ?: EsDeThemeValue.Pair(0f, 0f)
    val left = pos.x - origin.x * size.x
    val top = pos.y - origin.y * size.y
    return left <= 0.02f && top <= 0.02f && left + size.x >= 0.98f && top + size.y >= 0.98f
}
