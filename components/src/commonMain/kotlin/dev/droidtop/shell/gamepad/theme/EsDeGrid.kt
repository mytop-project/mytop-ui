package dev.droidtop.shell.gamepad.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeGridConfig
import dev.droidtop.library.theme.EsDeGridLayout
import dev.droidtop.library.theme.EsDeSelectorLayer
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.esDeEntryLabel
import dev.droidtop.library.theme.esDeGridConfig
import dev.droidtop.library.theme.esDeGridItemCenter
import dev.droidtop.library.theme.esDeGridScrollRow
import dev.droidtop.library.theme.layoutEsDeGrid
import dev.droidtop.shell.gamepad.esDeSwipeSteps
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadCadence
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.padRow

/**
 * Real ES-DE `<grid>` rendering -- a port of
 * `GridComponent<T>::calculateLayout()`/`render()`, with the arithmetic
 * living in [layoutEsDeGrid]/[esDeGridConfig]/[esDeGridItemCenter]/
 * [esDeGridScrollRow] (runtime-common's own `EsDeGridLayout.kt`) so it
 * can be unit tested off-device.
 *
 * A grid entry in ES-DE is up to three stacked layers: a background, the
 * item image or its name as text, and the selector, which the theme
 * places above, between or below them via `selectorLayer`. That is what
 * this draws, in that order, with no tile chrome of its own: the surface
 * belongs to the theme's `backgroundColor`/`backgroundImage` and
 * `selectorColor`/`selectorImage` layers. Item spacing is AUTO-CALCULATED
 * from `itemScale` when a theme doesn't declare it, as in ES-DE.
 *
 * A system's item count is not drawn on the tile: ES-DE's mechanism for
 * it is a `systemdata` text element the theme places where it wants,
 * which droidtop renders.
 *
 * `imageType` is honored, through the same `EsDeListItem.esDePrimaryImage` the
 * carousel uses.
 *
 * `defaultImage`, `textBackgroundCornerRadius` and the
 * `imageColorEnd`/`imageGradientType`/`imageSelectedColorEnd`/
 * `imageSelectedGradientType` positional gradients are honored: see
 * `EsDeListItem.esDePrimaryImage` and [esDeColorShiftGradient].
 *
 * Honestly still unimplemented, and NOT faked: `imageCropPos`, the four
 * `textHorizontalScroll*` properties, and `fadeAbovePrimary`. Real ES-DE's own easing between
 * scroll rows and between item scales is not ported either -- the
 * resting positions are real, the motion between them is a plain Compose
 * animation.
 */
@Composable
internal fun EsDeGrid(
    element: EsDeThemeElement,
    items: List<EsDePrimaryEntry>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier,
    screenWidth: Dp,
    screenHeight: Dp,
    // Same real quicksysselect convention as EsDeTextList's own
    // (mytop-project/tracker#43): a GAMELIST grid steps within its own row on
    // Left/Right same as always, but AT the row's edge, bubbles to the
    // sibling-system switch instead of doing nothing -- matching
    // GridPad's already-correct edge behaviour for droidtop's own
    // unthemed grids (GridPad.kt's own doc comment). A SYSTEM-level grid
    // keeps its previous always-consumed behaviour.
    gamelist: Boolean = false,
    initialFocusIndex: Int = 0,
    tileFontFamily: FontFamily? = null,
    spokenList: (Int) -> Modifier = { Modifier },
    onFocusedIndexChanged: (Int) -> Unit = {},
    image: @Composable (EsDePrimaryImage) -> Unit,
) {
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.045f
    val fontSizeSp = with(LocalDensity.current) { (fontSizeFraction * esDeFontScreenSize(screenWidth, screenHeight).value).dp.toSp() }
    // Real `imageInterpolation` -- same real property, same two literals
    // as the carousel's; see esDeFilterQuality.
    val imageFilterQuality = esDeFilterQuality(element, "imageInterpolation") ?: FilterQuality.Low
    val imageFit = when (element.valueOrNull<EsDeThemeValue.Str>("imageFit")?.value) {
        "fill" -> ContentScale.FillBounds
        "cover" -> ContentScale.Crop
        else -> ContentScale.Fit
    }
    val imageCropAlignment = esDeCropAlignment(element, "imageCropPos")
    val config = remember(element, screenWidth, screenHeight) {
        esDeGridConfig(element, screenWidth.value, screenHeight.value)
    }

    var cursor by remember { mutableStateOf(initialFocusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }

    fun moveCursor(index: Int) {
        if (items.isEmpty()) return
        cursor = index.coerceIn(0, items.lastIndex)
        onFocusedIndexChanged(cursor)
    }

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val layout = remember(config, maxWidth, maxHeight) {
            layoutEsDeGrid(config, maxWidth.value, maxHeight.value)
        }

        val scrollRow = esDeGridScrollRow(layout, cursor)
        val animatedScrollRow by animateFloatAsState(
            targetValue = scrollRow,
            animationSpec = if (config.instantRowTransitions) snap() else tween(durationMillis = 250),
            label = "esDeGridScrollRow",
        )
        val scrollOffset = (config.itemSizeY + config.itemSpacingY) * animatedScrollRow

        // Real render window (GridComponent.h:692-728): whole rows only,
        // starting one row above the first visible one so a partially
        // scrolled row still draws.
        val visibleRows = kotlin.math.ceil(layout.visibleRows).toInt()
        val firstRow = kotlin.math.max(0, kotlin.math.ceil(animatedScrollRow).toInt() - 1)
        val startIndex = firstRow * layout.columns
        val endIndex = kotlin.math.min(items.size, startIndex + layout.columns * (visibleRows + 2))
        // Real draw order: every other entry first, the cursor's entry
        // last, so a scaled-up selected item is never overlapped by its
        // own neighbours.
        val drawOrder = (startIndex until endIndex).filter { it != cursor } +
            listOfNotNull(cursor.takeIf { it in startIndex until endIndex })

        // Real `GridComponent::input`: left/right step one entry, up/down
        // step a whole row. The GRID owns the cursor and the keys -- items
        // are render output with no focus identity of their own, the same
        // real architecture as the carousel and the textlist. This sits on
        // an inner full-size box rather than the outer one because the
        // column count it steps by is only known once the grid has been
        // measured.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (firstItemFocus != null) Modifier.focusRequester(firstItemFocus) else Modifier)
                .focusable()
                .then(spokenList(cursor))
                // A grid takes horizontal drags as columns and vertical
                // ones as whole rows, the same two meanings its own
                // Left/Right and Up/Down have.
                .esDeSwipeSteps(horizontal = 1, vertical = layout.columns) { delta ->
                    moveCursor(cursor + delta)
                }
                .onPad(cadence = PadCadence.THEMED_LIST) { press ->
                    fun step(delta: Int): Boolean {
                        moveCursor(cursor + delta)
                        return true
                    }
                    // Left/Right at a real edge of the current row: left to
                    // the sibling-system switch when this is a gamelist
                    // (tracker#43); consumed (a no-op) otherwise.
                    fun stepColumn(delta: Int): Boolean {
                        if (items.isEmpty()) return true
                        val atEdge = if (delta < 0) {
                            cursor % layout.columns == 0
                        } else {
                            cursor % layout.columns == layout.columns - 1 || cursor == items.lastIndex
                        }
                        if (!atEdge) moveCursor(cursor + delta)
                        return !atEdge || !gamelist
                    }
                    when (press.action) {
                        GamepadAction.A -> {
                            items.getOrNull(cursor)?.onSelect?.invoke()
                            true
                        }
                        GamepadAction.LEFT -> stepColumn(-1)
                        GamepadAction.RIGHT -> stepColumn(1)
                        GamepadAction.UP -> step(-layout.columns)
                        GamepadAction.DOWN -> step(layout.columns)
                        else -> false
                    }
                },
        ) {
            for (index in drawOrder) {
                val item = items.getOrNull(index) ?: continue
                // Keyed by the entry: the selected entry is drawn last, so slots by position changed entry on
                // every move (mytop-project/tracker#941).
                key(item.key) {
                    EsDeGridEntry(
                        item = item,
                        config = config,
                        layout = layout,
                        index = index,
                        scrollOffset = scrollOffset,
                        selected = index == cursor,
                        fontSize = fontSizeSp,
                        fontFamily = tileFontFamily,
                        imageContentScale = imageFit,
                        imageCropAlignment = imageCropAlignment,
                        imageFilterQuality = imageFilterQuality,
                        image = image,
                        onSelect = {
                            moveCursor(index)
                            item.onSelect()
                        },
                    )
                }
            }
        }
    }
}

/**
 * One grid entry: its real layers, drawn in real ES-DE's own order
 * (`GridComponent::render`'s per-entry block) -- the selector when
 * `selectorLayer` is `bottom`, then the background, then the selector
 * when it is `middle`, then the item itself, then the selector when it
 * is `top` (the real default).
 */
@Composable
private fun EsDeGridEntry(
    item: EsDePrimaryEntry,
    config: EsDeGridConfig,
    layout: EsDeGridLayout,
    index: Int,
    scrollOffset: Float,
    selected: Boolean,
    imageFilterQuality: FilterQuality,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    imageContentScale: ContentScale,
    imageCropAlignment: androidx.compose.ui.Alignment,
    image: @Composable (EsDePrimaryImage) -> Unit,
    onSelect: () -> Unit,
) {
    val center = esDeGridItemCenter(config, layout, index)
    val centerX = center.first
    val centerY = center.second - scrollOffset
    val scale by animateFloatAsState(
        targetValue = if (selected) config.itemScale else 1f,
        animationSpec = if (config.instantItemTransitions) snap() else tween(durationMillis = 250),
        label = "esDeGridItemScale",
    )
    val opacity = if (selected) 1f else config.unfocusedItemOpacity
    val saturation = if (selected) config.imageSaturation else (config.unfocusedItemSaturation ?: config.imageSaturation)
    val dimming = if (selected) 1f else config.unfocusedItemDimming

    // Real `scaleInwards` (GridComponent.h:834-856): an item on an edge
    // grows toward the middle of the grid instead of off it, which is
    // exactly a shifted scale origin.
    var originX = 0.5f
    var originY = 0.5f
    if (config.scaleInwards && scale != 1f) {
        if (index < layout.columns) originY = 0f
        if (index % layout.columns == 0) originX = 0f
        if (index % layout.columns == layout.columns - 1) originX = 1f
    }

    if (config.selectorLayer == EsDeSelectorLayer.BOTTOM && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity, image)
    }

    // Real background layer: an image when the theme gives one (color
    // shifted by backgroundColor if it gives that too), otherwise a rect
    // -- and NOTHING at all when the theme declares neither, which is
    // real ES-DE's own mHasBackgroundColor behavior and the reason this
    // element must not carry a built-in card of its own.
    val backgroundImage = config.backgroundImage
    if (backgroundImage != null) {
        image(EsDePrimaryImage(
            path = backgroundImage,
            alignment = Alignment.Center,
            filterQuality = FilterQuality.Low,
            contentScale = ContentScale.FillBounds,
            colorFilter = config.backgroundColor?.let {
                esDeImageColorFilter(colorOfPacked(it), saturation, 0f, dimming)
            },
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.backgroundRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity },
        ))
    } else {
        val backgroundColor = config.backgroundColor
        if (backgroundColor != null) {
            Box(
                modifier = Modifier
                    .placeGridLayer(centerX, centerY, config, config.backgroundRelativeScale, scale, originX, originY)
                    .graphicsLayer { alpha = opacity }
                    .clip(RoundedCornerShape(config.backgroundCornerRadius.dp))
                    .background(
                        esDeGradient(backgroundColor, config.backgroundColorEnd, config.backgroundGradientHorizontal),
                    ),
            )
        }
    }

    if (config.selectorLayer == EsDeSelectorLayer.MIDDLE && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity, image)
    }

    // The item itself -- an image, or its name as text when it has none,
    // which is real ES-DE's own fallback rather than a placeholder.
    if (item.logoPath != null) {
        // Real `imageColorEnd`/`imageSelectedColorEnd` positional gradient
        // -- see [esDeColorShiftGradient]; the flat shift drops out of the
        // ColorFilter when one is active so the color isn't applied twice.
        val shift = (if (selected) config.imageSelectedColor else config.imageColor)?.let { colorOfPacked(it) }
        val shiftEnd = (if (selected) config.imageSelectedColorEnd else config.imageColorEnd)?.let { colorOfPacked(it) }
        val horizontal =
            if (selected) config.imageSelectedGradientHorizontal else config.imageGradientHorizontal
        val gradient = esDeHasColorGradient(shift, shiftEnd)
        image(EsDePrimaryImage(
            path = item.logoPath,
            contentScale = imageContentScale,
            // Real `imageCropPos` (GridComponent.h:1074) -- the part of the
            // item image an `imageFit=cover` crop keeps.
            alignment = imageCropAlignment,
            filterQuality = imageFilterQuality,
            colorFilter = esDeImageColorFilter(
                if (gradient) null else shift,
                saturation,
                config.imageBrightness,
                dimming,
            ),
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.imageRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity }
                .clip(RoundedCornerShape(config.imageCornerRadius.dp))
                .esDeColorShiftGradient(shift, shiftEnd, horizontal)
                .padRow(onClick = onSelect),
        ))
    } else {
        Box(
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.textRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity }
                // Real `textBackgroundCornerRadius` (GridComponent.h:394,
                // set on this exact fallback TextComponent and nothing
                // else) -- rounds the text item's own background box.
                .clip(RoundedCornerShape(config.textBackgroundCornerRadius.dp))
                .background(
                    colorOfPacked(if (selected) config.textSelectedBackgroundColor else config.textBackgroundColor),
                )
                .padRow(onClick = onSelect),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            // Same item-label path as the carousel, for the same reason: ES-DE
            // builds the grid's fallback item from the identical
            // TextComponent with the identical arguments
            // (GridComponent.h:386-397 against CarouselComponent.h:385-399),
            // so `lineSpacing` and the `textHorizontalScroll*` group behave
            // the same in both.
            EsDeItemLabel(
                label = esDeEntryLabel(
                    name = item.label,
                    letterCase = config.letterCase,
                    collectionKind = item.collectionKind,
                    letterCaseAutoCollections = config.letterCaseAutoCollections,
                    letterCaseCustomCollections = config.letterCaseCustomCollections,
                    systemNameSuffix = config.systemNameSuffix,
                    letterCaseSystemNameSuffix = config.letterCaseSystemNameSuffix,
                    sourceSystemName = item.sourceSystemName,
                ),
                color = colorOfPacked(if (selected) config.textSelectedColor else config.textColor),
                width = (config.itemSizeX * config.textRelativeScale * scale).dp,
                height = (config.itemSizeY * config.textRelativeScale * scale).dp,
                fontSize = fontSize,
                fontFamily = fontFamily,
                lineSpacing = config.lineSpacing,
                textAlign = TextAlign.Center,
                scrolling = if (config.textHorizontalScrolling) {
                    EsDeItemLabelScroll(
                        speed = config.textHorizontalScrollSpeed,
                        delayMs = config.textHorizontalScrollDelayMs,
                        gap = config.textHorizontalScrollGap,
                    )
                } else {
                    null
                },
            )
        }
    }

    if (config.selectorLayer == EsDeSelectorLayer.TOP && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity, image)
    }
}

/**
 * The grid's real selector layer -- an image when the theme gives one
 * (color shifted by `selectorColor` if it gives that too), a rounded
 * gradient rect when it gives only a color, and nothing at all when it
 * gives neither, which is real ES-DE's own `mHasSelectorColor` gate.
 */
@Composable
private fun EsDeGridSelector(
    config: EsDeGridConfig,
    centerX: Float,
    centerY: Float,
    scale: Float,
    originX: Float,
    originY: Float,
    opacity: Float,
    image: @Composable (EsDePrimaryImage) -> Unit,
) {
    val selectorImage = config.selectorImage
    if (selectorImage != null) {
        image(EsDePrimaryImage(
            path = selectorImage,
            alignment = Alignment.Center,
            filterQuality = FilterQuality.Low,
            contentScale = ContentScale.FillBounds,
            colorFilter = config.selectorColor?.let { esDeImageColorFilter(colorOfPacked(it), 1f, 0f, 1f) },
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.selectorRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity },
        ))
        return
    }
    val selectorColor = config.selectorColor ?: return
    Box(
        modifier = Modifier
            .placeGridLayer(centerX, centerY, config, config.selectorRelativeScale, scale, originX, originY)
            .graphicsLayer { alpha = opacity }
            .clip(RoundedCornerShape(config.selectorCornerRadius.dp))
            .background(esDeGradient(selectorColor, config.selectorColorEnd, config.selectorGradientHorizontal)),
    )
}

/**
 * Places one of a grid entry's layers: a box of `itemSize *
 * relativeScale` centred on the item's own cell centre, scaled about
 * [originX]/[originY] -- which is real `calculateOffsetPos`'s own result
 * expressed the way Compose expresses it.
 */
private fun Modifier.placeGridLayer(
    centerX: Float,
    centerY: Float,
    config: EsDeGridConfig,
    relativeScale: Float,
    scale: Float,
    originX: Float,
    originY: Float,
): Modifier {
    val width = config.itemSizeX * relativeScale
    val height = config.itemSizeY * relativeScale
    return this
        .absoluteOffset(x = (centerX - width / 2f).dp, y = (centerY - height / 2f).dp)
        .size(width = width.dp, height = height.dp)
        .graphicsLayer {
            transformOrigin = TransformOrigin(originX, originY)
            scaleX = scale
            scaleY = scale
        }
}

/** Real two-stop gradient, in whichever direction the element's own `*GradientType` asked for. */
private fun esDeGradient(start: Long, end: Long, horizontal: Boolean): Brush {
    val colors = listOf(colorOfPacked(start), colorOfPacked(end))
    return if (horizontal) Brush.horizontalGradient(colors) else Brush.verticalGradient(colors)
}

/** Real packed-RRGGBBAA to Compose color, for the layout layer's own color fields (which stay graphics-type-free). */
private fun colorOfPacked(packed: Long): Color = colorOf(EsDeThemeValue.Color(packed))
