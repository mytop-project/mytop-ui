package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeHorizontalAlignment
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.EsDeVerticalAlignment
import dev.droidtop.library.theme.applyTo
import dev.droidtop.library.theme.esDeLetterCase
import dev.droidtop.library.theme.esDeHorizontalAlignment
import dev.droidtop.library.theme.esDeVerticalAlignment
import dev.droidtop.library.theme.strOrNull

fun esDeFontScreenSize(viewWidth: Dp, viewHeight: Dp): Dp =
    if (viewHeight > viewWidth) viewWidth else viewHeight

fun esDeTextAlign(element: EsDeThemeElement): TextAlign =
    when (esDeHorizontalAlignment(element.strOrNull("horizontalAlignment"))) {
        EsDeHorizontalAlignment.CENTER -> TextAlign.Center
        EsDeHorizontalAlignment.RIGHT -> TextAlign.End
        EsDeHorizontalAlignment.LEFT -> TextAlign.Start
    }

/**
 * Real `verticalAlignment` as the alignment of the text inside the
 * element's own box, which is exactly what real ES-DE's own `yOff`
 * computes (TextComponent.cpp:283-297: top -> 0, bottom -> size.y -
 * textHeight, center -> half of that, and no offset at all when the text
 * is taller than the box). The horizontal axis stays `Start` here because
 * the child fills the box's width and its own [TextAlign] does that axis
 * -- mirroring ES-DE, where horizontal alignment is baked into the text
 * cache and only the vertical offset is applied at draw time.
 */
fun esDeVerticalBoxAlignment(element: EsDeThemeElement): Alignment =
    when (esDeVerticalAlignment(element.strOrNull("verticalAlignment"))) {
        EsDeVerticalAlignment.TOP -> Alignment.TopStart
        EsDeVerticalAlignment.BOTTOM -> Alignment.BottomStart
        EsDeVerticalAlignment.CENTER -> Alignment.CenterStart
    }

/**
 * Real ES-DE `TextComponent` vertical fit, ported from
 * TextComponent.cpp:770-785 (the text cache's own `offsetY`) and
 * TextComponent.cpp:280-316 (the `verticalAlignment` switch).
 *
 * ES-DE decides three separate things by comparing the declared `size.y`
 * with the font's own line height (`Font::getHeight(lineSpacing)`):
 *
 * - `size.y == 0` means ONE LINE: the box becomes the line
 *   (TextComponent.cpp:771-772), it is not a zero-height box.
 * - Text is MULTI-LINE only when the box is taller than one line
 *   (:785, `mSize.y > lineHeight`). A shorter box gets a single line --
 *   clipped at the box's width, never wrapped into a second row.
 * - When the LINE is taller than the box, ES-DE centres the line ON the
 *   box with a NEGATIVE offset, `(mSize.y - lineHeight) / 2` (:777-779),
 *   so it overflows equally above and below. The `verticalAlignment`
 *   switch only runs in the opposite case, `mSize.y > textHeight` (:283).
 *
 * Laying the line out INSIDE such a box would push it down by the whole
 * difference. Slate's vertical gamelist is that shape: its metadata
 * labels and values are `0.155 0.02` boxes with a `0.026` font and the two
 * rows sit `0.023` apart, so the labels would land on the values beneath
 * them (portrait capture 2026-09-11). The same arithmetic applies to every
 * themed text box, which is why this is one helper used by both
 * text-bearing paths rather than a Slate special case.
 */
data class EsDeTextBoxFit(
    /** The box ES-DE lays the text out in; never zero. */
    val height: Dp,
    val maxLines: Int,
    /** True when the line is taller than the box and must overflow it, centred. */
    val overflows: Boolean,
)

fun esDeTextBoxFit(boxHeight: Dp, lineHeight: Dp): EsDeTextBoxFit {
    val height = if (boxHeight <= 0.dp) lineHeight else boxHeight
    val multiLine = height > lineHeight
    return EsDeTextBoxFit(
        height = height,
        maxLines = if (multiLine) Int.MAX_VALUE else 1,
        overflows = lineHeight > height,
    )
}

/**
 * The Compose half of [esDeTextBoxFit]'s negative `offsetY`: measure the
 * line at its natural height and centre it on the box, which is what
 * placing a taller child in a shorter layout node with
 * `Alignment.CenterVertically` computes -- the same
 * `(box - line) / 2` ES-DE writes by hand.
 */
fun Modifier.esDeTextOverflow(fit: EsDeTextBoxFit): Modifier =
    if (fit.overflows) this.wrapContentHeight(Alignment.CenterVertically, unbounded = true) else this

/**
 * One text-bearing element drawn the way real ES-DE's own `TextComponent`
 * draws one: inside the element's OWN box, aligned on both axes.
 *
 * Shared by `clock`, `datetime` and `gamelistinfo`: the box is what gives
 * `horizontalAlignment`/`verticalAlignment` something to align inside
 * (decaffe declares `horizontalAlignment` on four of its own `datetime`
 * elements and on both its clocks). `text` shares the same two resolvers
 * (and so the same centre default) but keeps its own body, because its `container*`
 * scrolling branch and its `backgroundMargins` handling have no
 * equivalent on these three.
 *
 * Both real branches:
 * - With a declared `size`, that box IS the size and alignment applies
 *   inside it (TextComponent.cpp:283-297).
 * - With none, real ES-DE's `mAutoCalcExtent` is `{1, 0}`
 *   (TextComponent.cpp:32), so `onTextChanged` sets `mSize.x` to the
 *   MEASURED text width and `mSize.y` to one line height
 *   (TextComponent.cpp:772, :797-801) -- alignment inside a box that
 *   tightly fits the text is a no-op, but `origin` is then applied
 *   against that real measured size, which is what [EsDeAutoOriginBox]
 *   exists for. A zero size passed to [positionOf] would ignore `origin`.
 *
 * `lineSpacing` is read here too (TextComponent.cpp:673-674, clamped
 * 0.5-3.0, applied as `mFont->getHeight(mLineSpacing)`), so a `datetime`
 * with a box taller than one line spaces its lines as declared (decaffe
 * declares it on one).
 */
@Composable
fun EsDeAlignedTextBlock(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    text: String,
    color: Color,
    fontSizeSp: TextUnit,
    fontFamily: FontFamily? = null,
    background: EsDeBackgroundBox? = null,
) {
    val textAlign = esDeTextAlign(element)
    val lineSpacing = (element.valueOrNull<EsDeThemeValue.FloatValue>("lineSpacing")?.value ?: 1.5f)
        .coerceIn(0.5f, 3f)
    val size = element.valueOrNull<EsDeThemeValue.Pair>("size")
    if (size != null) {
        val (width, height) = sizeOf(element, viewWidth, viewHeight)
        // Same ES-DE arithmetic as `text`'s own sized branch; a
        // `datetime` IS a TextComponent there (DateTimeComponent derives
        // from it), so Slate's `releasedate` sat in the same overlap.
        val fit = esDeTextBoxFit(height, with(LocalDensity.current) { fontSizeSp.toDp() } * lineSpacing)
        val (offsetX, offsetY) = positionOf(element, viewWidth, viewHeight, width, fit.height)
        Box(
            // The background box is applied OUTSIDE `size` on purpose: real
            // ES-DE draws the rect at `size + leading + trailing` padding
            // (DateTimeComponent.cpp:170-172), so the pads grow the painted
            // rect rather than shrinking the text area inside a fixed box.
            modifier = Modifier
                .absoluteOffset(x = offsetX, y = offsetY)
                .esDeRotation(element)
                .let { if (background != null) it.esDeBackgroundBox(background) else it }
                .size(width = width, height = fit.height),
            contentAlignment = esDeVerticalBoxAlignment(element),
        ) {
            Text(
                text = text,
                color = color,
                fontSize = fontSizeSp,
                fontFamily = fontFamily,
                lineHeight = fontSizeSp * lineSpacing,
                textAlign = textAlign,
                maxLines = fit.maxLines,
                // Real ES-DE abbreviates rather than cutting: whatever
                // does not fit the box loses glyphs until the ellipsis
                // glyph fits (Font.cpp:1074-1078). Compose's own default
                // is a hard clip, which would cut "RELEASED:" to
                // "RELEASE".
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().esDeTextOverflow(fit),
            )
        }
    } else {
        EsDeAutoOriginBox(
            viewWidth = viewWidth,
            viewHeight = viewHeight,
            posFraction = element.valueOrNull<EsDeThemeValue.Pair>("pos") ?: EsDeThemeValue.Pair(0f, 0f),
            originFraction = element.valueOrNull<EsDeThemeValue.Pair>("origin") ?: EsDeThemeValue.Pair(0f, 0f),
        ) {
            Box(
                modifier = Modifier
                    .esDeRotation(element)
                    .let { if (background != null) it.esDeBackgroundBox(background) else it },
            ) {
                Text(
                    text = text,
                    color = color,
                    fontSize = fontSizeSp,
                    fontFamily = fontFamily,
                    lineHeight = fontSizeSp * lineSpacing,
                    textAlign = textAlign,
                )
            }
        }
    }
}

/**
 * Origin-correction for an auto-sized element (see [EsDeThemedText]'s
 * own doc comment). Measures [content] against loose constraints (bounded only by
 * the themed area itself, so a long string still wraps rather than
 * overflowing unbounded), THEN computes `pos*view - measuredSize*origin`
 * using that REAL measured size, then places it there -- the standard
 * Compose pattern (a custom [Layout]) for "position depends on this
 * child's own rendered size," which a pre-computed `absoluteOffset`
 * modifier genuinely cannot express since it runs before the child is
 * ever measured.
 */
@Composable
fun EsDeAutoOriginBox(
    viewWidth: Dp,
    viewHeight: Dp,
    posFraction: EsDeThemeValue.Pair,
    originFraction: EsDeThemeValue.Pair,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, _ ->
        val maxWidthPx = viewWidth.roundToPx()
        val maxHeightPx = viewHeight.roundToPx()
        val childConstraints = androidx.compose.ui.unit.Constraints(maxWidth = maxWidthPx, maxHeight = maxHeightPx)
        val placeable = measurables.firstOrNull()?.measure(childConstraints)
        val w = placeable?.width ?: 0
        val h = placeable?.height ?: 0
        val posXPx = (viewWidth.toPx() * posFraction.x).toInt()
        val posYPx = (viewHeight.toPx() * posFraction.y).toInt()
        val x = posXPx - (w * originFraction.x).toInt()
        val y = posYPx - (h * originFraction.y).toInt()
        layout(maxWidthPx, maxHeightPx) {
            placeable?.place(x, y)
        }
    }
}

fun sizeOf(element: EsDeThemeElement, viewWidth: Dp, viewHeight: Dp): kotlin.Pair<Dp, Dp> {
    val size = element.valueOrNull<EsDeThemeValue.Pair>("size")
        ?: element.valueOrNull<EsDeThemeValue.Pair>("maxSize")
        ?: EsDeThemeValue.Pair(0.2f, 0.2f)
    return viewWidth * size.x to viewHeight * size.y
}

data class EsDeBackgroundBox(
    val color: Color?,
    val colorEnd: Color?,
    val gradientHorizontal: Boolean,
    val padStart: Dp,
    val padEnd: Dp,
    val padTop: Dp,
    val padBottom: Dp,
    val cornerRadius: Dp,
)

/**
 * Real `backgroundMargins`, the `text`/`datetime` sibling of the clock's
 * padding group, and a different shape from it.
 *
 * It is a (LEADING, TRAILING) pair on the X AXIS ONLY: ES-DE translates by
 * `-margins.x` and draws the rect `mSize.x + margins.x + margins.y` wide by
 * `mSize.y` tall -- the height is never touched (TextComponent.cpp:263-274).
 * BOTH components scale against screen WIDTH and clamp to 0-0.5
 * (TextComponent.cpp:616, DateTimeComponent.cpp:289-291). So reading the
 * pair as (horizontal, vertical) would pad the
 * wrong axis with the wrong number, and a `datetime` never takes the
 * clock's own `backgroundHorizontalPadding`/`backgroundVerticalPadding` at
 * all: DateTimeComponent gates those on `mClockMode` and this one on
 * `!mClockMode` (:289, :294), so exactly one of the two applies per element
 * type.
 */
fun backgroundMarginsBoxOf(
    element: EsDeThemeElement,
    viewWidth: Dp,
    opacity: Float,
): EsDeBackgroundBox {
    val raw = element.valueOrNull<EsDeThemeValue.Color>("backgroundColor")?.let { colorOf(it) }
    val margins = element.valueOrNull<EsDeThemeValue.Pair>("backgroundMargins")
    val radius = (element.valueOrNull<EsDeThemeValue.FloatValue>("backgroundCornerRadius")?.value ?: 0f)
        .coerceIn(0f, 0.5f)
    return EsDeBackgroundBox(
        color = raw?.copy(alpha = raw.alpha * opacity),
        // TextComponent has no gradient background: only the clock, the help
        // bar and the status bar carry `backgroundColorEnd`.
        colorEnd = raw?.copy(alpha = raw.alpha * opacity),
        gradientHorizontal = true,
        padStart = viewWidth * (margins?.x ?: 0f).coerceIn(0f, 0.5f),
        padEnd = viewWidth * (margins?.y ?: 0f).coerceIn(0f, 0.5f),
        padTop = 0.dp,
        padBottom = 0.dp,
        cornerRadius = (radius * viewWidth.value).dp,
    )
}

/**
 * The colour of a clock or system status that names none: ES-DE's white, unless the element declares a background white
 * is unreadable on, then black. A light theme's pale pill under a white Wi-Fi icon was invisible (rig, droidtop
 * 0.2.0-dev.1931, mytop-project/tracker#559).
 */
fun inkOver(element: EsDeThemeElement): Color {
    val plate = element.valueOrNull<EsDeThemeValue.Color>("backgroundColor")?.let { colorOf(it) }
        ?.takeIf { it.alpha > 0.4f } ?: return Color.White
    return Color(dev.droidtop.notices.ColorMath.pickOn(plate.copy(alpha = 1f).toArgb()))
}

fun backgroundBoxOf(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    opacity: Float,
): EsDeBackgroundBox {
    val raw = element.valueOrNull<EsDeThemeValue.Color>("backgroundColor")?.let { colorOf(it) }
    val color = raw?.copy(alpha = raw.alpha * opacity)
    // Real default: `backgroundColorEnd` absent means "same as
    // backgroundColor", which degenerates to the flat fill -- never a
    // transparent second stop (DateTimeComponent.cpp:258-261).
    val rawEnd = element.valueOrNull<EsDeThemeValue.Color>("backgroundColorEnd")?.let { colorOf(it) } ?: raw
    val colorEnd = rawEnd?.copy(alpha = rawEnd.alpha * opacity)
    // Real default and real invalid-value fallback are both "horizontal"
    // (DateTimeComponent.cpp:263-275).
    val gradientHorizontal =
        element.valueOrNull<EsDeThemeValue.Str>("backgroundGradientType")?.value != "vertical"
    val h = element.valueOrNull<EsDeThemeValue.Pair>("backgroundHorizontalPadding")
    val v = element.valueOrNull<EsDeThemeValue.Pair>("backgroundVerticalPadding")
    val radius = (element.valueOrNull<EsDeThemeValue.FloatValue>("backgroundCornerRadius")?.value ?: 0f)
        .coerceIn(0f, 0.5f)
    return EsDeBackgroundBox(
        color = color,
        colorEnd = colorEnd,
        gradientHorizontal = gradientHorizontal,
        padStart = viewWidth * (h?.x ?: 0f).coerceIn(0f, 1f),
        padEnd = viewWidth * (h?.y ?: 0f).coerceIn(0f, 1f),
        padTop = viewHeight * (v?.x ?: 0f).coerceIn(0f, 1f),
        padBottom = viewHeight * (v?.y ?: 0f).coerceIn(0f, 1f),
        cornerRadius = (radius * viewWidth.value).dp,
    )
}

/**
 * Applies an [EsDeBackgroundBox] so the WRAPPED CONTENT still lands at
 * the element's own resolved position: the box itself shifts up/left by
 * the leading pads and then pads the content back down/right by the same
 * amounts, reproducing real ES-DE's translate(-padding.x, -padding.y)
 * followed by a rect of size + leading + trailing
 * (DateTimeComponent.cpp:163-175). A no-op when the theme declares no
 * `backgroundColor` -- real ES-DE's own guard is exactly that
 * (mClockBgColor != 0x00000000, DateTimeComponent.cpp:163).
 */
fun Modifier.esDeBackgroundBox(box: EsDeBackgroundBox): Modifier {
    if (box.color == null) return this
    val end = box.colorEnd ?: box.color
    return this
        .absoluteOffset(x = -box.padStart, y = -box.padTop)
        .let { if (box.cornerRadius > 0.dp) it.clip(RoundedCornerShape(box.cornerRadius)) else it }
        .let {
            if (end == box.color) {
                it.background(box.color)
            } else if (box.gradientHorizontal) {
                it.background(Brush.horizontalGradient(listOf(box.color, end)))
            } else {
                it.background(Brush.verticalGradient(listOf(box.color, end)))
            }
        }
        .padding(start = box.padStart, end = box.padEnd, top = box.padTop, bottom = box.padBottom)
}


/** Draws a themed clock from the host's formatted local time. */
@Composable
fun EsDeClockFace(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    formatted: String,
    fontFamily: FontFamily? = null,
) {
    // Real `letterCase` -- clock is a DateTimeComponent, which derives from
    // TextComponent and so inherits LETTER_CASE through
    // TextComponent::applyTheme (DateTimeComponent.cpp:341,
    // TextComponent.cpp:643-658: uppercase/lowercase/capitalize/none).
    val cased = esDeLetterCase(element.strOrNull("letterCase"))?.applyTo(formatted) ?: formatted
    val color = element.valueOrNull<EsDeThemeValue.Color>("color")?.let { colorOf(it) } ?: inkOver(element)
    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    // Same real scaling axis as EsDeThemedText/textlist rows, but a
    // different real default: DateTimeComponent.cpp's own real default is
    // FONT_SIZE_SMALL (0.035), not TextComponent's FONT_SIZE_MEDIUM
    // (0.045), checked against ES-DE source.
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.035f
    val fontSizeSp = with(LocalDensity.current) { (fontSizeFraction * esDeFontScreenSize(viewWidth, viewHeight).value).dp.toSp() }
    // Real clock background box (DateTimeComponent.cpp:163-175, guarded on
    // `backgroundColor` exactly as ES-DE guards on mClockBgColor) -- see
    // EsDeBackgroundBox. Five of the ten themes measured for this pass set
    // its padding, and a clock with a declared backgroundColor draws its
    // box behind the time.
    val background = backgroundBoxOf(element, viewWidth, viewHeight, opacity)
    EsDeAlignedTextBlock(
        element = element,
        fontFamily = fontFamily,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        text = cased,
        color = color.copy(alpha = color.alpha * opacity),
        fontSizeSp = fontSizeSp,
        background = background,
    )
}

/** Uses launch history when a game has no measured play duration. */
fun playtimeLabel(seconds: Long, lastPlayedEpochMs: Long?, playCount: Long): String = when {
    seconds > 0 -> dev.droidtop.lib.ui.format.ValueFormat.duration(seconds)
    lastPlayedEpochMs != null || playCount > 0 -> "Played"
    else -> "Never played"
}
