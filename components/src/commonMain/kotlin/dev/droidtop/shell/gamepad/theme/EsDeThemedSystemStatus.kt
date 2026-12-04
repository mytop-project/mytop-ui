package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.floatOrNull
import dev.droidtop.library.theme.pathOrNull
import dev.droidtop.shell.gamepad.BatteryGlyph
import dev.droidtop.shell.gamepad.GamingNetwork
import dev.droidtop.shell.gamepad.GamingNetworkGlyph
import dev.droidtop.shell.gamepad.GamingStatus
import kotlin.math.roundToInt

@Composable
fun EsDeThemedSystemStatus(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    snapshot: GamingStatus,
    fontFamily: FontFamily?,
    showNetworkStatus: Boolean = true,
    drawIcon: @Composable (String, Color, Float, Modifier) -> Boolean = { _, _, _, _ -> false },
) {
    val entriesRaw = element.valueOrNull<EsDeThemeValue.Str>("entries")?.value?.lowercase()
    val entries = entriesRaw?.split(Regex("[,\\s]+"))?.filter { it.isNotBlank() }
        ?: listOf("wifi", "cellular", "battery")
    val showAll = entries.contains("all")

    val batteryPercent = snapshot.batteryPercent
    val batteryCharging = snapshot.charging

    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    val color = element.valueOrNull<EsDeThemeValue.Color>("color")?.let { colorOf(it) } ?: inkOver(element)
    // Real ES-DE property for this element specifically is "height" (a
    // single float, no "size" pair at all -- confirmed against its real
    // schema), unlike most other element types.
    val heightFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("height")?.value ?: 0.03f
    val heightDp = (heightFraction * viewHeight.value).dp
    val (offsetX, offsetY) = positionOf(element, viewWidth, viewHeight, height = heightDp)

    // Real `customIcon` (SystemStatusComponent.cpp:310-330): an
    // attribute-keyed PATH per status icon, whose real attribute values
    // are literally "icon_wifi"/"icon_cellular"/"icon_battery_charging"/
    // "icon_battery_low"/"icon_battery_medium"/"icon_battery_high"/
    // "icon_battery_full"/"icon_bluetooth" -- so the parser's own
    // attribute-keyed storage key (see ES_DE_PROPERTY_ATTRIBUTE_MAP) is
    // "customIcon_icon_wifi" and so on. Real ES-DE's own defaults are
    // bundled Qt-resource SVGs droidtop has no copy of (the same real
    // licensing reason EsDeThemedBadges documents), so a theme's own icons
    // are the ONLY real art available here -- without this the four
    // measured themes that ship a full status-icon set still rendered
    // unicode glyphs.
    fun customIcon(name: String): String? =
        element.pathOrNull("customIcon_icon_$name")

    // Real battery-level bands, transcribed from
    // SystemStatusComponent.cpp:88-97: charging wins outright, then
    // 0-25 low, 26-60 medium, 61-90 high, anything else full.
    fun batteryIconName(): String = when {
        batteryCharging -> "battery_charging"
        (batteryPercent ?: 0) <= 25 -> "battery_low"
        (batteryPercent ?: 0) <= 60 -> "battery_medium"
        (batteryPercent ?: 0) <= 90 -> "battery_high"
        else -> "battery_full"
    }

    // Each entry is the theme's own icon file, or the shell's own drawn glyph in the element's colour at its height,
    // never an emoji from the device's font (the glyphs differed by phone, mytop-project/tracker#659). The network entry
    // is the one connection: Wi-Fi or wired under "wifi", mobile under "cellular"; with no connection a theme's icon
    // set shows nothing, as ES-DE does, and the shell's glyph shows it crossed.
    val network = snapshot.network
    val wantsWifi = showAll || entries.contains("wifi")
    val wantsCellular = showAll || entries.contains("cellular")
    val networkIcon = when (network) {
        GamingNetwork.WIFI, GamingNetwork.ETHERNET -> customIcon("wifi").takeIf { wantsWifi }
        GamingNetwork.CELLULAR -> customIcon("cellular").takeIf { wantsCellular }
        GamingNetwork.NONE -> null
    }
    val showsNetwork = when (network) {
        GamingNetwork.WIFI, GamingNetwork.ETHERNET -> wantsWifi
        GamingNetwork.CELLULAR -> wantsCellular
        GamingNetwork.NONE -> wantsWifi && customIcon("wifi") == null
    }
    val showsBattery = (showAll || entries.contains("battery")) && batteryPercent != null
    // (icon file, or null for the shell's glyph; whether it is the battery entry)
    val parts = buildList<kotlin.Pair<String?, Boolean>> {
        if (showNetworkStatus && showsNetwork) add(networkIcon to false)
        if (showsBattery) add(customIcon(batteryIconName()) to true)
    }
    if (parts.isEmpty()) return

    // Real `entrySpacing` (SystemStatusComponent.cpp:304-308) -- a
    // fraction of screen WIDTH, the same axis real ES-DE uses for the help
    // bar's own entrySpacing.
    val entrySpacing = (element.valueOrNull<EsDeThemeValue.FloatValue>("entrySpacing")?.value ?: 0.005f) * viewWidth.value
    val background = backgroundBoxOf(element, viewWidth, viewHeight, opacity)
    // Real `textRelativeScale` (SystemStatusComponent.cpp:217-223, clamped
    // 0.5-1.0): the status bar's FONT is `mSize.y * textRelativeScale`, so
    // the property shrinks the battery percentage against the bar's own
    // height while the icons keep that full height (they are resized to
    // mSize.y at :100/:107). Nine of the fifteen collected themes declare
    // it, and without it a theme that sized its bar for icons got oversized
    // text beside them.
    val textRelativeScale = (element.floatOrNull("textRelativeScale") ?: 1f).coerceIn(0.5f, 1f)
    // The row's width is only known once measured, so its horizontal origin is applied here, and the row is kept
    // inside the view: a theme that right-anchors it (pos near 1, origin 1) ran it off the right edge, leaving half a
    // wifi glyph and no battery (mytop-project/tracker#658).
    val originX = element.valueOrNull<EsDeThemeValue.Pair>("origin")?.x ?: 0f
    Row(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val room = (viewWidth.roundToPx() - placeable.width).coerceAtLeast(0)
                val x = (offsetX.roundToPx() - (placeable.width * originX).roundToInt()).coerceIn(0, room)
                layout(placeable.width, placeable.height) { placeable.place(x, offsetY.roundToPx()) }
            }
            .esDeRotation(element)
            .esDeBackgroundBox(background),
        horizontalArrangement = Arrangement.spacedBy(entrySpacing.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        parts.forEach { (iconPath, isBattery) ->
            if (iconPath != null && drawIcon(iconPath, color, opacity, Modifier.height(heightDp))) return@forEach
            if (isBattery) {
                // The shell's battery glyph at the element's height, and its percent in the theme's font.
                val ink = color.copy(alpha = color.alpha * opacity)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(entrySpacing.dp)) {
                    BatteryGlyph(batteryPercent, batteryCharging, normal = ink, height = heightDp * 0.8f)
                    Text(
                        text = "$batteryPercent%",
                        color = ink,
                        fontSize = with(LocalDensity.current) { (heightDp * textRelativeScale).toSp() },
                        fontFamily = fontFamily,
                    )
                }
            } else {
                GamingNetworkGlyph(snapshot, normal = color.copy(alpha = color.alpha * opacity), height = heightDp)
            }
        }
    }
}
