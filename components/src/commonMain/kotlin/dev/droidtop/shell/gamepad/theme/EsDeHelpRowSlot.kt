package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeView
import dev.droidtop.library.theme.pairOrNull
import dev.droidtop.library.theme.esDeScopeAllows
import dev.droidtop.shell.gamepad.EsDeHelpRowSlot

/**
 * Where the one help row goes on this view: every declared
 * `<helpsystem>` merged in document order (a theme commonly declares
 * several, scope-gated), `posDimmed` winning while a menu is open, and
 * ES-DE's own component default (HelpComponent.cpp:23-27) when the theme
 * styles none. One answer for the renderer's own bar and for the shell's
 * bar drawn over a themed view (GamepadShell's help-row slot report).
 */
fun EsDeThemeView.helpRowSlot(vertical: Boolean, dimmed: Boolean = false): EsDeHelpRowSlot {
    val merged = mergedHelpSystem(dimmed)
    val pos = (if (dimmed) merged.pairOrNull("posDimmed") else null) ?: merged.pairOrNull("pos")
    val origin = merged.pairOrNull("origin")
    val default = EsDeHelpRowSlot.esDeDefault(vertical)
    return EsDeHelpRowSlot(
        posY = pos?.y ?: default.posY,
        originY = origin?.y ?: default.originY,
    )
}

/** Merges applicable help declarations in theme order. */
fun EsDeThemeView.mergedHelpSystem(dimmed: Boolean): EsDeThemeElement {
    return EsDeThemeElement(
        type = "helpsystem",
        key = "helpsystem_slot",
        properties = elements.values
            .filter { it.type == "helpsystem" && esDeScopeAllows(it, dimmed) }
            .fold(emptyMap()) { acc, element -> acc + element.properties },
    )
}
