package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.BADGE_SLOTS
import dev.droidtop.library.theme.EsDeControllers
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.esDeBadgeOverlay
import dev.droidtop.library.theme.floatOrNull
import dev.droidtop.library.theme.pairOrNull
import dev.droidtop.library.theme.pathOrNull
import dev.droidtop.library.theme.strOrNull

private val BADGE_GLYPHS = mapOf(
    "favorite" to "★",
    "completed" to "✔",
    "kidgame" to "☺",
    "broken" to "⚠",
    "controller" to "🎮",
    "altemulator" to "⚙",
    "manual" to "📖",
    "collection" to "🗂",
)

/** Draws the recorded badges using the theme's slot order, layout and artwork. */
@Composable
fun EsDeThemedBadges(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    recordedSlots: Set<String>,
    controllerShortName: String? = null,
    hasArtwork: (String) -> Boolean = { true },
    drawIcon: @Composable (EsDePrimaryImage) -> Unit,
) {
    val slotsRaw = element.valueOrNull<EsDeThemeValue.Str>("slots")?.value?.lowercase()
    val requestedSlots: List<String> = if (slotsRaw == null) {
        BADGE_SLOTS
    } else {
        val tokens = slotsRaw.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        if (tokens.contains("all")) {
            tokens.filter { it in BADGE_SLOTS } + BADGE_SLOTS.filter { it !in tokens }
        } else {
            tokens.filter { it in BADGE_SLOTS }
        }
    }

    val activeSlots = requestedSlots.filter { it in recordedSlots }
    if (activeSlots.isEmpty()) return

    val direction = element.valueOrNull<EsDeThemeValue.Str>("direction")?.value ?: "row"
    val alignment = element.valueOrNull<EsDeThemeValue.Str>("horizontalAlignment")?.value ?: "left"
    val lines = (element.valueOrNull<EsDeThemeValue.UInt>("lines")?.value?.toInt() ?: 2).coerceIn(1, 10)
    var itemsPerLine = (element.valueOrNull<EsDeThemeValue.UInt>("itemsPerLine")?.value?.toInt() ?: 4).coerceIn(1, 10)
    // Real ES-DE behavior: too many active badges for the declared grid
    // widens itemsPerLine to fit, rather than clipping/overflowing.
    if (itemsPerLine * lines < activeSlots.size) itemsPerLine = activeSlots.size

    val (width, height) = sizeOf(element, viewWidth, viewHeight)
    val (offsetX, offsetY) = positionOf(element, viewWidth, viewHeight, width, height)

    val itemMarginRaw = element.valueOrNull<EsDeThemeValue.Pair>("itemMargin")
    // Real ES-DE default: 1% of the real screen's own width/height --
    // viewWidth/viewHeight (this element's own view, usually close to
    // full-screen for the system/gamelist views badges actually appear
    // in) stands in for that, an honest approximation, not a literal
    // display-metrics query.
    val itemMarginX = if (itemMarginRaw != null) viewWidth * itemMarginRaw.x else viewWidth * 0.01f
    val itemMarginY = if (itemMarginRaw != null) viewHeight * itemMarginRaw.y else viewHeight * 0.01f

    val gridX = if (direction == "row") itemsPerLine else lines
    val gridY = if (direction == "row") lines else itemsPerLine

    val maxItemWidth = (width + itemMarginX - itemMarginX * gridX) / gridX
    val maxItemHeight = (height + itemMarginY - itemMarginY * gridY) / gridY
    val cellSize = if (maxItemWidth < maxItemHeight) maxItemWidth else maxItemHeight

    val alignOffsetX = when {
        alignment == "right" && direction == "row" ->
            width - (cellSize + itemMarginX) * gridX + itemMarginX
        alignment == "center" && direction == "row" ->
            (width - (cellSize + itemMarginX) * gridX + itemMarginX) / 2f
        else -> 0.dp
    }

    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    // Real BadgeComponent.cpp:327-352: `badgeIconColor` seeds BOTH stops,
    // `badgeIconColorEnd` replaces the second one on its own, and
    // `badgeIconGradientType` picks the axis (default horizontal, any
    // other literal warned about and treated as horizontal). Both stops
    // default to 0xFFFFFFFF, which is the no-shift white the glyph path
    // already used.
    val badgeColor = element.valueOrNull<EsDeThemeValue.Color>("badgeIconColor")?.let { colorOf(it) } ?: Color.White
    val badgeColorEnd =
        element.valueOrNull<EsDeThemeValue.Color>("badgeIconColorEnd")?.let { colorOf(it) } ?: badgeColor
    val badgeGradientHorizontal = element.strOrNull("badgeIconGradientType") != "vertical"
    // BadgeComponent.cpp:353-380 -- the same three properties again for
    // the controller OVERLAY, which has its own independent pair.
    val controllerColor =
        element.valueOrNull<EsDeThemeValue.Color>("controllerIconColor")?.let { colorOf(it) } ?: Color.White
    val controllerColorEnd =
        element.valueOrNull<EsDeThemeValue.Color>("controllerIconColorEnd")?.let { colorOf(it) } ?: controllerColor
    val controllerGradientHorizontal = element.strOrNull("controllerIconGradientType") != "vertical"
    // BadgeComponent.cpp:312-325 -- `badges` takes `interpolation` like
    // every other textured element.
    val filterQuality = esDeFilterQuality(element) ?: FilterQuality.Low
    val density = LocalDensity.current

    // One wrapper around the whole flexbox rather than per-cell placement in
    // the view's own coordinate space: real ES-DE's BadgeComponent is a
    // single GuiComponent whose children are laid out inside its own
    // `mSize` box and drawn under its own transform (FlexboxComponent.cpp's
    // `calculateLayout` positions every item relative to the component, and
    // BadgeComponent::render multiplies by getTransform once), so `rotation`
    // turns the grid as a unit. Per-cell offsets are now relative to this
    // box, which is also what makes the overlay geometry below agree with
    // ES-DE's own.
    Box(
        modifier = Modifier
            .absoluteOffset(x = offsetX, y = offsetY)
            .esDeRotation(element)
            .size(width = width, height = height),
    ) {
    activeSlots.forEachIndexed { index, slot ->
        val gx: Int
        val gy: Int
        if (direction == "row") {
            gx = index % gridX
            gy = index / gridX
        } else {
            gx = index / gridY
            gy = index % gridY
        }
        val cellX = alignOffsetX + (cellSize + itemMarginX) * gx
        val cellY = (cellSize + itemMarginY) * gy

        val customIcon = element.pathOrNull("badge_$slot")?.takeIf(hasArtwork)
        if (customIcon != null) {
            val gradient = esDeHasColorGradient(badgeColor, badgeColorEnd)
            drawIcon(EsDePrimaryImage(
                path = customIcon,
                alignment = Alignment.Center,
                contentScale = ContentScale.Fit,
                filterQuality = filterQuality,
                // A flat shift goes through the ColorFilter; a real
                // two-stop one goes through the positional Modulate pass,
                // and then the filter must NOT also multiply the colour in.
                colorFilter = esDeImageColorFilter(
                    shift = if (gradient) null else badgeColor,
                    saturation = 1f,
                    brightness = 0f,
                    dimming = 1f,
                ),
                modifier = Modifier.absoluteOffset(x = cellX, y = cellY).size(cellSize)
                    .esDeColorShiftGradient(badgeColor, badgeColorEnd, badgeGradientHorizontal)
                    .graphicsLayer { alpha = opacity },
            ))
        } else {
            Text(
                text = BADGE_GLYPHS[slot] ?: "?",
                color = badgeColor.copy(alpha = badgeColor.alpha * opacity),
                fontSize = with(density) { cellSize.toSp() },
                modifier = Modifier.absoluteOffset(x = cellX, y = cellY),
            )
        }

        // Real OVERLAY icon for the two slots that have one
        // (BadgeComponent.cpp:454-507). The ART is the part droidtop can
        // only get from the theme: ES-DE's own defaults for both -- the 36
        // `:/graphics/controllers/*.svg` files and
        // `badge_folderlink_overlay.svg` -- are Qt resources compiled into
        // its binary, the same assets droidtop already declines to
        // redistribute for the base badges and systemstatus icons. A theme
        // CAN supply them, and many do: `<customControllerIcon
        // controller="gamepad_snes">` and `customFolderLinkIcon` are real
        // schema properties, parsed here as `controller_<shortName>` and
        // `customFolderLinkIcon`. When the theme supplies nothing, no
        // overlay is drawn -- which is real ES-DE's own behaviour for an
        // overlay with no texture (FlexboxComponent.cpp:222 gates the whole
        // placement on `getTexture() != nullptr`), not a droidtop-only
        // shortcut. No glyph substitute here: the base badge already IS a
        // controller glyph, and stacking a second one on it would be
        // invented art rather than missing art.
        val overlayIcon = when (slot) {
            "controller" -> element.pathOrNull("controller_${EsDeControllers.byShortName(controllerShortName).shortName}")
            "folder" -> element.pathOrNull("customFolderLinkIcon")
            else -> null
        }
        if (overlayIcon != null && hasArtwork(overlayIcon)) {
            // Real clamps, which differ per slot: BadgeComponent.cpp:480-490
            // (folderLink) and :493-506 (controller).
            val posProperty = if (slot == "controller") "controllerPos" else "folderLinkPos"
            val sizeProperty = if (slot == "controller") "controllerSize" else "folderLinkSize"
            val maxSize = if (slot == "controller") 2f else 1f
            val pos = element.pairOrNull(posProperty)
            val overlay = esDeBadgeOverlay(
                baseX = cellX.value,
                baseY = cellY.value,
                baseWidth = cellSize.value,
                baseHeight = cellSize.value,
                overlayPositionX = pos?.x?.coerceIn(-1f, 2f) ?: 0.5f,
                overlayPositionY = pos?.y?.coerceIn(-1f, 2f) ?: 0.5f,
                overlaySize = element.floatOrNull(sizeProperty)?.coerceIn(0.1f, maxSize) ?: 0.5f,
            )
            val overlayIsController = slot == "controller"
            val overlayStart = if (overlayIsController) controllerColor else badgeColor
            val overlayEnd = if (overlayIsController) controllerColorEnd else badgeColorEnd
            val overlayHorizontal = if (overlayIsController) controllerGradientHorizontal else badgeGradientHorizontal
            val overlayGradient = esDeHasColorGradient(overlayStart, overlayEnd)
            drawIcon(EsDePrimaryImage(
                path = overlayIcon,
                alignment = Alignment.Center,
                contentScale = ContentScale.Fit,
                filterQuality = filterQuality,
                colorFilter = esDeImageColorFilter(
                    shift = if (overlayGradient) null else overlayStart,
                    saturation = 1f,
                    brightness = 0f,
                    dimming = 1f,
                ),
                modifier = Modifier
                    .absoluteOffset(x = overlay.x.dp, y = overlay.y.dp)
                    .size(overlay.size.dp)
                    .esDeColorShiftGradient(overlayStart, overlayEnd, overlayHorizontal)
                    .graphicsLayer { alpha = opacity },
            ))
        }
    }
    }
}
