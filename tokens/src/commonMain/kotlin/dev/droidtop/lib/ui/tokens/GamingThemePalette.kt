package dev.droidtop.lib.ui.tokens

import dev.droidtop.notices.ColorMath

/** Theme declarations supplied by the host's parser and asset resolver. */
class DeclaredGamingTheme(
    var ground: Int? = null,
    var texturePath: String? = null,
    var primary: Int? = null,
    var secondary: Int? = null,
    var surface: Int? = null,
    var accent: Int? = null,
    var bodyFont: String? = null,
    var displayFont: String? = null,
) {
    val any: Boolean
        get() = ground != null || primary != null || secondary != null || surface != null ||
            accent != null || bodyFont != null || displayFont != null
}

const val DISABLED_TEXT_FLOOR = 3.0

/** Derives the Gaming Mode roles from a theme's declared colors and assets. */
fun buildGamingThemePalette(d: DeclaredGamingTheme): ThemePalette {
    val base = ThemePalette.DEFAULT
    val m = ColorMath
    val ground = d.ground ?: base.ground
    // Which end of the scale text sits at: whichever the ground can carry.
    val ink = if (m.ratio(m.WHITE, ground) >= m.ratio(m.BLACK, ground)) m.WHITE else m.BLACK
    val overlay = d.surface?.let { m.over(it, ground) }
        ?.takeIf { m.ratio(it, ground) > 1.04 }
        ?: m.mix(ground, ink, 0.11)
    val card = m.mix(ground, ink, 0.10)
    val cardFocused = m.mix(ground, ink, 0.165)
    val cardInset = m.mix(ground, ink, 0.08)
    val hintBar = m.mix(ground, ink, 0.07)
    val chosenTile = m.mix(overlay, ink, 0.17)
    val surfaces = listOf(ground, overlay, card, cardFocused, cardInset, hintBar, chosenTile)

    val primary = m.ensure(d.primary ?: ink, surfaces, ColorMath.TEXT_FLOOR)
    val muted = m.ensure(d.secondary ?: m.mix(primary, overlay, 0.35), surfaces, ColorMath.TEXT_FLOOR)
    val value = m.ensure(m.mix(primary, muted, 0.35), surfaces, ColorMath.TEXT_FLOOR)
    val placeholder = m.ensure(m.mix(muted, ground, 0.2), surfaces, ColorMath.TEXT_FLOOR)
    val sectionLabel = m.ensure(m.mix(muted, ground, 0.1), surfaces, ColorMath.TEXT_FLOOR)
    val disabled = m.ensure(m.mix(primary, overlay, 0.5), surfaces, DISABLED_TEXT_FLOOR)
    // A theme that names no accent takes droidtop's azure, held to the text floor on its own surfaces by lightness
    // alone (ColorMath.ensure mixes toward white or black, never another hue): owner, 2026-10-24, mytop-project/tracker#644,
    // "do we still grant accents and stuff from the selected retro theme?" Its own accent, when it has one, wins.
    val accent = m.ensure(d.accent ?: base.accent, surfaces, ColorMath.TEXT_FLOOR)

    val plate = m.mix(ground, base.danger, 0.22)
    val plateFlat = m.over(m.withAlpha(plate, 0xCC), ground)
    val surfacesWithPlate = surfaces + plateFlat
    val danger = m.ensure(base.danger, surfacesWithPlate, ColorMath.TEXT_FLOOR)
    val affirmative = m.ensure(base.affirmative, surfaces, ColorMath.TEXT_FLOOR)
    val favourite = m.ensure(base.favourite, surfaces, ColorMath.TEXT_FLOOR)

    // The launch button is a fill with a label on it: the label is the
    // ink the rest of the chrome reads in, so the fill is what moves.
    val awayFromInk = if (m.luminance(primary) > 0.4) m.BLACK else m.WHITE
    val launch = m.ensureFill(m.mix(ground, accent, 0.40), primary, ColorMath.TEXT_FLOOR, awayFromInk)
    val launchFocused = m.ensureFill(m.mix(launch, primary, 0.12), primary, ColorMath.TEXT_FLOOR, awayFromInk)
    val onLaunchMuted = m.ensure(m.mix(primary, launch, 0.15), listOf(launch, launchFocused), ColorMath.TEXT_FLOOR)

    val selected = primary
    return ThemePalette(
        ground = ground,
        overlaySurface = overlay,
        card = card,
        cardFocused = cardFocused,
        cardInset = cardInset,
        hintBar = hintBar,
        onSurface = primary,
        onSurfaceMuted = muted,
        value = value,
        placeholder = placeholder,
        sectionLabel = sectionLabel,
        onSurfaceDisabled = disabled,
        accent = accent,
        onAccent = m.pickOn(accent),
        danger = danger,
        affirmative = affirmative,
        favourite = favourite,
        // Fills are the ink at low alpha, so they work on a light ground too.
        rowFill = m.withAlpha(ink, 0x0D),
        // A focused row is the accent at 22 percent (mytop-project/tracker#644, 4.5 "Focus"): the theme's accent where it has one.
        rowFillSelected = m.withAlpha(accent, 0x38),
        cardOutline = m.withAlpha(ink, 0x1F),
        hintPillOutline = m.withAlpha(ink, 0x33),
        selected = selected,
        onSelected = m.pickOn(selected),
        scrim = m.withAlpha(ground, 0xCC),
        dangerPlate = m.withAlpha(plate, 0xCC),
        launch = launch,
        launchFocused = launchFocused,
        launchDisabled = cardInset,
        onLaunchMuted = onLaunchMuted,
        bodyFontPath = d.bodyFont,
        displayFontPath = d.displayFont,
        textureImagePath = d.texturePath,
        declared = true,
    )
}

/** Body text under High contrast (docs/SPEC.md 7k, "High contrast"): WCAG AAA. */
const val HIGH_CONTRAST_FLOOR = 7.0

/**
 * [colors] under High contrast: every text role moved the shortest way to 7:1 over every surface it is drawn
 * on (contrast wins over the theme's hue when both cannot hold). Pure.
 */
fun highContrastGamingPalette(colors: ThemePalette): ThemePalette {
    val m = ColorMath
    val surfaces = listOf(colors.ground, colors.overlaySurface, colors.card, colors.cardFocused, colors.cardInset, colors.hintBar)
    fun strong(fg: Int) = m.ensure(fg, surfaces, HIGH_CONTRAST_FLOOR)
    return colors.copy(
        onSurface = strong(colors.onSurface),
        onSurfaceMuted = strong(colors.onSurfaceMuted),
        value = strong(colors.value),
        placeholder = strong(colors.placeholder),
        sectionLabel = strong(colors.sectionLabel),
        accent = strong(colors.accent),
    )
}

/** Built-in Gaming Mode appearance when no theme supplies colors. */
fun defaultGamingPalette(light: Boolean): ThemePalette = if (light) DEFAULT_LIGHT else ThemePalette.DEFAULT

private val DEFAULT_LIGHT: ThemePalette by lazy {
    buildGamingThemePalette(
        DeclaredGamingTheme(ground = 0xFFF2F3F5.toInt(), accent = 0xFF1F5FD1.toInt()),
    ).copy(declared = false)
}
