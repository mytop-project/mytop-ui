package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue

/** Draws a normalized game rating with the theme's clipped icon rows or the built-in stars. */
@Composable
fun EsDeThemedRating(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    rating: Float,
    useThemeIcons: Boolean = true,
    drawIcon: @Composable (String, FilterQuality, Modifier) -> Unit,
) {
    val hideIfZero = element.valueOrNull<EsDeThemeValue.Bool>("hideIfZero")?.value ?: false
    if (hideIfZero && rating <= 0f) return
    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    val (width, height) = sizeOf(element, viewWidth, viewHeight)
    val (offsetX, offsetY) = positionOf(element, viewWidth, viewHeight, width, height)
    val filledPath = element.valueOrNull<EsDeThemeValue.Path>("filledPath")?.resolved
    val unfilledPath = element.valueOrNull<EsDeThemeValue.Path>("unfilledPath")?.resolved
    val filterQuality = esDeFilterQuality(element) ?: FilterQuality.Low

    if (useThemeIcons && filledPath != null && unfilledPath != null) {
        // Real RatingComponent geometry (RatingComponent.cpp:79-83 and the
        // identical block at :160-163): the icons are ONE tiled image row
        // spanning the element's whole width, and the rating clips the
        // filled row at round(width * value) -- a CONTINUOUS clip, so a
        // 0.7 rating renders three and a half stars, never a count
        // rounded to whole stars.
        //
        // Real `overlay` (RatingComponent.cpp:294-295, default true at
        // :24): with overlay ON the unfilled row is drawn full width and
        // the filled row painted over it; with overlay OFF the unfilled
        // row is ALSO clipped, to start exactly where the filled row ends
        // (RatingComponent.cpp:81-82), so the two abut instead of
        // overlapping. That matters for semi-transparent icon art, where
        // overlapping doubles the alpha.
        val overlay = element.valueOrNull<EsDeThemeValue.Bool>("overlay")?.value ?: true
        val filledWidth = width * rating.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .absoluteOffset(x = offsetX, y = offsetY)
                .esDeRotation(element)
                .size(width = width, height = height)
                .graphicsLayer { alpha = opacity },
        ) {
            Box(
                modifier = Modifier
                    .absoluteOffset(x = if (overlay) 0.dp else filledWidth)
                    .size(width = if (overlay) width else width - filledWidth, height = height)
                    .clipToBounds(),
            ) {
                EsDeRatingIconRow(
                    path = unfilledPath,
                    rowWidth = width,
                    height = height,
                    // The unfilled row is always drawn from the row's own
                    // left edge; when it is clipped it is the BOX that
                    // moves, not the icons inside it.
                    shiftX = if (overlay) 0.dp else -filledWidth,
                    filterQuality = filterQuality,
                    drawIcon = drawIcon,
                )
            }
            Box(
                modifier = Modifier
                    .size(width = filledWidth, height = height)
                    .clipToBounds(),
            ) {
                EsDeRatingIconRow(
                    path = filledPath,
                    rowWidth = width,
                    height = height,
                    shiftX = 0.dp,
                    filterQuality = filterQuality,
                    drawIcon = drawIcon,
                )
            }
        }
    } else {
        // No theme-supplied star art: the same honest unicode fallback as
        // before, which can only show whole stars.
        val filledStars = kotlin.math.round(rating * 5).toInt().coerceIn(0, 5)
        val color = element.valueOrNull<EsDeThemeValue.Color>("color")?.let { colorOf(it) } ?: Color.White
        Text(
            text = "★".repeat(filledStars) + "☆".repeat(5 - filledStars),
            color = color.copy(alpha = color.alpha * opacity),
            fontSize = with(LocalDensity.current) { height.toSp() },
            modifier = Modifier
                .absoluteOffset(x = offsetX, y = offsetY)
                .esDeRotation(element),
        )
    }
}

/**
 * One full-width row of five identical rating icons -- real ES-DE tiles a
 * single icon texture NUM_RATING_STARS times across the element
 * (RatingComponent.cpp's own mIconFilled/mIconUnfilled are tiled images
 * the width of the whole component), which is what makes the fractional
 * clip above land inside a star rather than between two.
 */
@Composable
private fun EsDeRatingIconRow(
    path: String,
    rowWidth: Dp,
    height: Dp,
    shiftX: Dp,
    filterQuality: FilterQuality,
    drawIcon: @Composable (String, FilterQuality, Modifier) -> Unit,
) {
    Row(
        modifier = Modifier
            .absoluteOffset(x = shiftX)
            // requiredSize, not size: this row is deliberately wider than
            // the clipping Box it sits inside, and plain size() would be
            // clamped by that Box's constraints -- which is exactly the
            // clip the fractional geometry depends on.
            .requiredSize(width = rowWidth, height = height),
    ) {
        repeat(5) {
            drawIcon(path, filterQuality, Modifier.requiredSize(width = rowWidth / 5, height = height))
        }
    }
}
