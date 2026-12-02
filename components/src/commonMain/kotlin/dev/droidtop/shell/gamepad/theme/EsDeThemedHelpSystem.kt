package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeControllerFamily
import dev.droidtop.library.theme.EsDeHelpButton
import dev.droidtop.library.theme.EsDeLetterCase
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.applyTo
import dev.droidtop.library.theme.colorOrNull
import dev.droidtop.library.theme.esDeHelpButtonIconKey
import dev.droidtop.library.theme.floatOrNull
import dev.droidtop.library.theme.pairOrNull
import dev.droidtop.library.theme.pathOrNull
import dev.droidtop.library.theme.strOrNull
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.padRow

@Composable
fun EsDeThemedHelpSystem(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    hints: List<kotlin.Pair<GamepadAction, String>>,
    dimmed: Boolean,
    fontFamily: FontFamily?,
    controllerFamily: EsDeControllerFamily?,
    labelFor: (GamepadAction) -> String,
    press: (GamepadAction) -> Unit,
    drawIcon: @Composable (String, Color, Modifier) -> Boolean = { _, _, _ -> false },
) {
    if (hints.isEmpty()) return
    // Real ES-DE's own dimmed-variant fallback (HelpComponent.cpp:97-294):
    // a `*Dimmed` property applies only while the background is dimmed,
    // and when the theme omits it the undimmed value is used rather than a
    // separate default.
    fun dimmedFloat(name: String): Float? =
        (if (dimmed) element.floatOrNull("${name}Dimmed") else null) ?: element.floatOrNull(name)
    fun dimmedColor(name: String): Color? =
        ((if (dimmed) element.colorOrNull("${name}Dimmed") else null) ?: element.colorOrNull(name))
            ?.let { colorOf(EsDeThemeValue.Color(it)) }

    // HelpComponent.cpp:97-101.
    val pos = (if (dimmed) element.pairOrNull("posDimmed") else null) ?: element.pairOrNull("pos")
    // ES-DE's own default help position, not the top-left corner: the
    // component has a place of its own before any theme styles it
    // (HelpComponent.cpp:23-27 -- 0.012 of the width, 0.9515 of the
    // height, or 0.975 in a vertical window), so a theme that declares
    // <helpsystem> without a <pos> -- or declares none at all, now that
    // this row is drawn for every themed view -- gets that place rather
    // than a row over the view's own title.
    val helpDefaultPos = dev.droidtop.shell.gamepad.EsDeHelpRowSlot.esDeDefault(vertical = viewHeight > viewWidth)
    val offsetX = viewWidth * (pos?.x ?: 0.012f)
    val offsetY = viewHeight * (pos?.y ?: helpDefaultPos.posY)
    // `origin` says which point of the bar `pos` names. decaffe declares
    // `<origin>0 0.5</origin>`, so ES-DE centres the bar vertically on pos;
    // with decaffe's pos near the bottom edge, hanging the bar's TOP there
    // would clip it off the window (capture, 2026-09-11). Every other
    // element goes through `positionOf`, which subtracts origin * size;
    // this one cannot, because the bar's size is whatever its hints
    // measure to, so origin is applied after measurement instead.
    val origin = element.pairOrNull("origin")
    val originX = origin?.x ?: 0f
    val originY = origin?.y ?: helpDefaultPos.originY
    // HelpComponent.cpp defaults (0x777777FF, gray) for BOTH colors, so a
    // theme that sets only one of textColor/iconColor gets ES-DE's gray
    // for the other.
    val defaultHelpColor = Color(0xFF777777)
    val textColor = dimmedColor("textColor") ?: defaultHelpColor
    val iconColor = dimmedColor("iconColor") ?: defaultHelpColor
    // HelpComponent.cpp:288-294 -- BOTH `opacity` and `opacityDimmed`
    // clamp to 0.2..1.0 on this element, not 0..1: real ES-DE refuses to
    // let a theme make the help bar invisible: a theme asking for 0 gets
    // it at 20%.
    val opacity = (dimmedFloat("opacity") ?: 1f).coerceIn(0.2f, 1f)
    // Real default: HelpComponent constructs with FONT_SIZE_SMALL (0.035),
    // not 0.025 -- confirmed against real ES-DE source (Font.h/HelpComponent.h).
    val fontSizeFraction = dimmedFloat("fontSize") ?: 0.035f
    val fontSizeSp = with(LocalDensity.current) { (fontSizeFraction * esDeFontScreenSize(viewWidth, viewHeight).value).dp.toSp() }
    // ES-DE HelpComponent.cpp: entrySpacing is a fraction of screen
    // WIDTH, not height (help-bar spacing is the one exception to the
    // height-based convention), with a default of 0.00833.
    // HelpComponent.cpp:272-275 gives the dimmed variant the same 0..0.04
    // clamp.
    val entrySpacing = (dimmedFloat("entrySpacing") ?: 0.00833f).coerceIn(0f, 0.04f) * viewWidth.value
    // Real `iconTextSpacing` (HelpComponent.cpp:277-278) -- the gap
    // between one entry's own button glyph and its label, clamped to
    // 0..0.04 and, like entrySpacing, a fraction of screen WIDTH
    // (HelpComponent.cpp:687). Real default 0.00416
    // (HelpComponent.cpp:47).
    val iconTextSpacing = (dimmedFloat("iconTextSpacing") ?: 0.00416f)
        .coerceIn(0f, 0.04f) * viewWidth.value
    // Real `entryRelativeScale` (HelpComponent.cpp:182-183), clamped to
    // 0.2..3.0. Real ES-DE only ever applies it to SHRINK the label font
    // (HelpComponent.cpp:194-200, all three branches gated on < 1.0) --
    // above 1.0 the font is left alone and the ICON is what changes,
    // divided by the scale so it grows relative to the text
    // (HelpComponent.cpp:664-667). Both halves are reproduced here; a
    // value of exactly 1.0 is a no-op either way.
    val entryRelativeScale = (element.floatOrNull("entryRelativeScale") ?: 1f)
        .coerceIn(0.2f, 3.0f)
    val labelFontSizeSp = if (entryRelativeScale < 1f) fontSizeSp * entryRelativeScale else fontSizeSp
    val iconFontSizeSp = if (entryRelativeScale < 1f) fontSizeSp else fontSizeSp / entryRelativeScale
    // Real background box -- same group, same geometry, same source as
    // clock/systemstatus (HelpComponent.cpp:133-180), padding included.
    val background = backgroundBoxOf(element, viewWidth, viewHeight, opacity)
    // HelpComponent.cpp:51 and :674-678 -- the help bar's own letterCase
    // default is UPPERCASE, unlike every other element's NONE.
    val helpLetterCase = when (element.strOrNull("letterCase")) {
        "lowercase" -> EsDeLetterCase.LOWERCASE
        "capitalize" -> EsDeLetterCase.CAPITALIZE
        "none" -> EsDeLetterCase.NONE
        else -> EsDeLetterCase.UPPERCASE
    }
    val textFirst = element.strOrNull("entryLayout") == "textFirst"
    Row(
        modifier = Modifier
            .absoluteOffset(x = offsetX, y = offsetY)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.place(
                        x = -(placeable.width * originX).toInt(),
                        y = -(placeable.height * originY).toInt(),
                    )
                }
            }
            .esDeRotation(element)
            .esDeBackgroundBox(background)
            .graphicsLayer { alpha = opacity },
        horizontalArrangement = Arrangement.spacedBy(entrySpacing.dp),
    ) {
        hints.forEach { (action, label) ->
            // Real ES-DE HelpComponent draws an icon glyph in `iconColor`
            // beside a text label in `textColor` -- no pill/background
            // behind the glyph at all. A pill filled with textColor would
            // be illegible: decaffe keys both colors to the same palette
            // family (see colors.xml's own mainFontColor-driven scheme),
            // so glyph and pill would be the same color.
            Row(
                horizontalArrangement = Arrangement.spacedBy(iconTextSpacing.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padRow { press(action) },
            ) {
                // Real `entryLayout` (HelpComponent.cpp:254-268, and the two
                // grid-building branches at :693-720): "iconFirst" is the
                // real default, "textFirst" swaps the glyph and the label
                // within every entry. An invalid value warns and keeps the
                // default.
                // Real `customButtonIcon`: the parser stores each
                // declaration under its own `button` attribute
                // (`customButtonIcon_button_a_XBOX`), and
                // esDeHelpButtonIconKey is ES-DE's own assignIcons
                // mapping from a help entry to that attribute value.
                val buttonArt = esDeHelpButton(action)
                    ?.let { button -> controllerFamily?.let { esDeHelpButtonIconKey(button, it) } }
                    ?.let { element.pathOrNull("customButtonIcon_$it") }
                val icon = @Composable {
                    val iconModifier = Modifier.size(with(LocalDensity.current) { iconFontSizeSp.toDp() })
                    val drawn = buttonArt != null && drawIcon(buttonArt, iconColor, iconModifier)
                    if (!drawn) {
                        Text(
                            labelFor(action),
                            color = iconColor,
                            fontSize = iconFontSizeSp,
                            fontFamily = fontFamily,
                        )
                    }
                }
                val text = @Composable {
                    Text(
                        // Real `letterCase` on the help bar, whose real
                        // DEFAULT is "uppercase" (HelpComponent.cpp:51), not
                        // "as written": ES-DE uppercases help labels unless a
                        // theme asks otherwise, and only three values do
                        // anything here -- lowercase, capitalize, and the
                        // uppercase default (:674-678).
                        helpLetterCase.applyTo(label),
                        color = textColor,
                        fontSize = labelFontSizeSp,
                        fontFamily = fontFamily,
                    )
                }
                if (textFirst) {
                    text()
                    icon()
                } else {
                    icon()
                    text()
                }
            }
        }
    }
}

/**
 * droidtop's own [GamepadAction] to the button ES-DE's help bar has art
 * for. Three actions map onto a COMBINED ES-DE key rather than one of
 * their own, because ES-DE ships no single-direction left/right art and
 * no per-stick click art: its own icon map has `left/right`,
 * `up/down/left/right` and one `thumbstickclick`
 * (HelpComponent.cpp:461-468). Null for an action ES-DE draws no icon
 * for at all, which keeps droidtop's own text label.
 */
private fun esDeHelpButton(action: GamepadAction): EsDeHelpButton? = when (action) {
    GamepadAction.A -> EsDeHelpButton.A
    // droidtop's BACK is the same physical B button its own key map binds
    // it to (GamepadKeyMap.labelFor draws "B" for both).
    GamepadAction.B, GamepadAction.BACK -> EsDeHelpButton.B
    GamepadAction.X -> EsDeHelpButton.X
    GamepadAction.Y -> EsDeHelpButton.Y
    GamepadAction.START -> EsDeHelpButton.START
    GamepadAction.SELECT -> EsDeHelpButton.BACK
    GamepadAction.UP -> EsDeHelpButton.DPAD_UP
    GamepadAction.DOWN -> EsDeHelpButton.DPAD_DOWN
    GamepadAction.LEFT, GamepadAction.RIGHT -> EsDeHelpButton.DPAD_LEFTRIGHT
    GamepadAction.L -> EsDeHelpButton.SHOULDER_L
    GamepadAction.R -> EsDeHelpButton.SHOULDER_R
    GamepadAction.L2 -> EsDeHelpButton.TRIGGER_L
    GamepadAction.R2 -> EsDeHelpButton.TRIGGER_R
    GamepadAction.L3, GamepadAction.R3 -> EsDeHelpButton.THUMBSTICK_CLICK
}
