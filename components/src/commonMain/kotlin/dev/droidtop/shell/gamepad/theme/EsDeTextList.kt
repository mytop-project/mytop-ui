package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.key.key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDePrimaryAlignment
import dev.droidtop.library.theme.EsDeTextListConfig
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.esDeEntryLabel
import dev.droidtop.library.theme.esDeIndicatorPrefix
import dev.droidtop.library.theme.esDeTextListConfig
import dev.droidtop.library.theme.layoutEsDeTextList
import dev.droidtop.shell.gamepad.esDeSwipeSteps
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadCadence
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.padRow

/**
 * Real ES-DE `<textlist>` rendering -- a port of
 * `TextListComponent<T>::render()`, with the arithmetic living in
 * [layoutEsDeTextList]/[esDeTextListConfig] (runtime-common's own
 * `EsDeTextListLayout.kt`) so it can be unit tested off-device.
 *
 * ES-DE draws a FIXED window of rows (its own `startEntry`/`screenCount`
 * arithmetic) with ONE selector bar positioned at
 * `(cursor - startEntry) * entrySize + selectorVerticalOffset`, not a
 * scrolling list where the highlight is a per-row background, and so does
 * this. With that model, the real selector (`selectorWidth`/
 * `selectorHeight`/`selectorHorizontalOffset`/`selectorVerticalOffset`/
 * `selectorColor`/`selectorColorEnd`/`selectorGradientType`/
 * `selectorImagePath`), the real primary/secondary and selected/
 * selected-secondary color pairs, the real selected-row background
 * (`selectedBackgroundColor`/`selectedSecondaryBackgroundColor`/
 * `selectedBackgroundMargins`/`selectedBackgroundCornerRadius`), the real
 * `horizontalMargin`, the full real `letterCase` set and the real
 * `indicators` prefix all render.
 *
 * Horizontal row padding is ES-DE's `horizontalMargin`, whose default is
 * zero.
 *
 * Honestly still unimplemented, and NOT faked: the four
 * `textHorizontalScroll*` properties (real ES-DE scrolls a too-long row
 * horizontally rather than clipping it), `selectorImageTile` (a tiled
 * selector image needs a repeating image shader), `collectionIndicators`
 * (real ES-DE only shows those while a custom collection is being edited
 * IN the list, a mode droidtop has no equivalent of -- its collection
 * editor is a separate screen), and `fadeAbovePrimary`.
 */
@Composable
internal fun EsDeTextList(
    element: EsDeThemeElement,
    items: List<EsDePrimaryEntry>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier,
    onFocusedIndexChanged: (Int) -> Unit,
    screenWidth: Dp,
    screenHeight: Dp,
    // Real ES-DE quicksysselect (mytop-project/tracker#43): Left/Right in a
    // GAMELIST textlist means "jump to the sibling system's gamelist",
    // the same convention the main system carousel and EsDeGrid's own
    // edge already have -- never "move within this list" (a vertical
    // textlist has no horizontal movement of its own to begin with). A
    // SYSTEM-level textlist (a theme that lists systems as text rather
    // than a carousel) swallows Left/Right: droidtop has no established
    // meaning for them there, and no theme to verify one against.
    gamelist: Boolean = false,
    initialFocusIndex: Int = 0,
    rowFontFamily: FontFamily? = null,
    spokenList: (Int) -> Modifier = { Modifier },
    image: @Composable (EsDePrimaryImage) -> Unit,
) {
    // Real ES-DE default font size for a textlist. Fraction of the THEMED
    // area (see EsDeSystemListView's own screenWidth/screenHeight doc
    // comment), not a fixed 1080 reference.
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.045f
    val fontSizeDp = fontSizeFraction * esDeFontScreenSize(screenWidth, screenHeight).value
    val fontSizeSp = with(LocalDensity.current) { fontSizeDp.dp.toSp() }

    var cursor by remember { mutableStateOf(initialFocusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }

    // Real `TextListComponent::input` -> `List::listInput`: the LIST owns
    // the cursor and the keys, rows are render output. Real ES-DE builds
    // its textlist with `ListLoopType::LIST_PAUSE_AT_END`, so unlike the
    // system carousel it deliberately does NOT wrap around.
    fun step(delta: Int): Boolean {
        if (items.isEmpty()) return true
        cursor = (cursor + delta).coerceIn(0, items.size - 1)
        onFocusedIndexChanged(cursor)
        return true
    }

    BoxWithConstraints(
        modifier = (if (firstItemFocus != null) modifier.focusRequester(firstItemFocus) else modifier)
            .focusable()
            .then(spokenList(cursor))
            .clipToBounds()
            .esDeSwipeSteps(vertical = 1) { step(it) }
            .onPad(cadence = PadCadence.THEMED_LIST) { press ->
                when (press.action) {
                    GamepadAction.A -> {
                        items.getOrNull(cursor)?.onSelect?.invoke()
                        true
                    }
                    GamepadAction.UP -> step(-1)
                    GamepadAction.DOWN -> step(1)
                    // A gamelist leaves Left/Right to the sibling-system
                    // switch above it (GamesSection, GamepadShell.kt,
                    // tracker#43); a system list has no meaning for them.
                    GamepadAction.LEFT, GamepadAction.RIGHT -> !gamelist
                    else -> false
                }
            },
    ) {
        val listWidth = maxWidth.value
        val listHeight = maxHeight.value
        val config = remember(element, listWidth, listHeight, screenWidth, screenHeight, fontSizeDp) {
            esDeTextListConfig(
                element = element,
                width = listWidth,
                height = listHeight,
                screenWidth = screenWidth.value,
                screenHeight = screenHeight.value,
                fontSize = fontSizeDp,
            )
        }
        val window = layoutEsDeTextList(config, listHeight, cursor, items.size)

        // Real draw order (TextListComponent.h:331-345): the selector bar
        // first, every row on top of it.
        if (items.isNotEmpty() && window.startEntry < window.listCutoff) {
            val selectorModifier = Modifier
                .absoluteOffset(x = window.selectorX.dp, y = window.selectorY.dp)
                .size(width = config.selectorWidth.dp, height = config.selectorHeight.dp)
            val selectorImagePath = config.selectorImagePath
            if (selectorImagePath != null) {
                image(EsDePrimaryImage(
                    path = selectorImagePath,
                    alignment = Alignment.Center,
                    filterQuality = FilterQuality.Low,
                    contentScale = ContentScale.FillBounds,
                    // Real `mSelectorImage.setColorShift(mSelectorColor)`
                    // -- a MULTIPLY over the image, not a replacement.
                    colorFilter = esDeImageColorFilter(
                        shift = colorOfPacked(config.selectorColor),
                        saturation = 1f,
                        brightness = 0f,
                        dimming = 1f,
                    ),
                    modifier = selectorModifier,
                ))
            } else {
                val start = colorOfPacked(config.selectorColor)
                val end = colorOfPacked(config.selectorColorEnd)
                Box(
                    modifier = selectorModifier.background(
                        if (config.selectorColorGradientHorizontal) {
                            Brush.horizontalGradient(listOf(start, end))
                        } else {
                            Brush.verticalGradient(listOf(start, end))
                        },
                    ),
                )
            }
        }

        for (index in window.visibleIndices) {
            val item = items.getOrNull(index) ?: continue
            // Keyed by the entry, not the slot: a scroll by one row used to hand every slot the next entry's name, so
            // every row's text was laid out again; now a row moves with its entry and only its offset and the two
            // selection colors change (mytop-project/tracker#941, cause 4).
            key(item.key) {
                val selected = index == cursor
                // Real color selection (TextListComponent.h:373-384): the
                // primary/secondary pair is chosen by ENTRY TYPE, then the
                // selected variant of that pair by the cursor.
                val color = when {
                    item.isSecondary && selected -> config.selectedSecondaryColor
                    item.isSecondary -> config.secondaryColor
                    selected -> config.selectedColor
                    else -> config.primaryColor
                }
                val backgroundColor = when {
                    !selected -> 0L
                    item.isSecondary -> config.selectedSecondaryBackgroundColor
                    else -> config.selectedBackgroundColor
                }
                EsDeTextListRow(
                    item = item,
                    config = config,
                    color = colorOfPacked(color),
                    backgroundColor = colorOfPacked(backgroundColor),
                    fontSize = fontSizeSp,
                    fontFamily = rowFontFamily,
                    y = window.rowY(index).dp,
                    onSelect = {
                        cursor = index
                        onFocusedIndexChanged(index)
                        item.onSelect()
                    },
                )
            }
        }
    }
}

@Composable
private fun EsDeTextListRow(
    item: EsDePrimaryEntry,
    config: EsDeTextListConfig,
    color: Color,
    backgroundColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    y: Dp,
    onSelect: () -> Unit,
) {
    // Real name construction (GamelistBase.cpp:896-949): the indicator
    // prefix goes on first, and letterCase is applied to the whole
    // resulting string afterwards -- not the other way round.
    val label = esDeEntryLabel(
        name = esDeIndicatorPrefix(config.indicators, item.favorite) + item.label,
        letterCase = config.letterCase,
        collectionKind = item.collectionKind,
        letterCaseAutoCollections = config.letterCaseAutoCollections,
        letterCaseCustomCollections = config.letterCaseCustomCollections,
        systemNameSuffix = config.systemNameSuffix,
        letterCaseSystemNameSuffix = config.letterCaseSystemNameSuffix,
        sourceSystemName = item.sourceSystemName,
    )
    val marginStart = config.selectedBackgroundMarginsX
    val marginEnd = config.selectedBackgroundMarginsY
    val selectorHorizontalOffset = config.selectorHorizontalOffset
    val selectorHeight = config.selectorHeight
    val cornerRadius = config.selectedBackgroundCornerRadius
    val verticalOffset = config.selectorVerticalOffset
    val drawBackground = backgroundColor.alpha > 0f

    Box(
        modifier = Modifier
            .absoluteOffset(y = y)
            .fillMaxWidth()
            .height(config.entrySize.dp)
            .padding(horizontal = config.horizontalMargin.dp),
        contentAlignment = when (config.alignment) {
            EsDePrimaryAlignment.LEFT -> androidx.compose.ui.Alignment.CenterStart
            EsDePrimaryAlignment.CENTER -> androidx.compose.ui.Alignment.Center
            EsDePrimaryAlignment.RIGHT -> androidx.compose.ui.Alignment.CenterEnd
        },
    ) {
        Text(
            label,
            color = color,
            fontSize = fontSize,
            fontFamily = fontFamily,
            // Real ES-DE TextListComponent rows are strictly single-line
            // -- a long title is abbreviated (or horizontally scrolls,
            // its `textHorizontalScrolling` feature, not built here yet),
            // never wrapped, so a long title never paints over the next
            // row.
            // The row is built with a maxLength of the list's own width
            // (TextListComponent.h:209-213), and text that exceeds it
            // loses glyphs until an ellipsis fits (Font.cpp:1074-1078) --
            // so the end of a long title reads as cut on purpose rather
            // than as a word that stops mid-letter.
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier
                // Real selected-row background (TextListComponent.h:
                // 421-444): a rect exactly as wide as the row's own TEXT
                // plus its margins -- which is why this is drawn behind
                // the measured text node rather than as a row-wide
                // background -- offset by the selector's own horizontal
                // offset and drawn at the selector's height.
                .drawBehind {
                    if (!drawBackground) return@drawBehind
                    drawRoundRect(
                        color = backgroundColor,
                        topLeft = Offset(
                            (selectorHorizontalOffset - marginStart).dp.toPx(),
                            verticalOffset.dp.toPx(),
                        ),
                        size = Size(
                            size.width + (marginStart + marginEnd).dp.toPx(),
                            selectorHeight.dp.toPx(),
                        ),
                        cornerRadius = CornerRadius(cornerRadius.dp.toPx()),
                    )
                }
                // Real touch-input fix, reported directly: nothing in
                // Gaming mode responded to taps -- the list's own
                // container-level key handling only covers D-pad/gamepad.
                .padRow(onClick = onSelect),
        )
    }
}

private fun colorOfPacked(packed: Long): Color = colorOf(EsDeThemeValue.Color(packed))
