package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeImageFit
import dev.droidtop.library.theme.EsDeStaticImageArea
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.esDeCropBias
import dev.droidtop.library.theme.esDeImageFittedSize
import dev.droidtop.library.theme.floatOrNull
import dev.droidtop.library.theme.pairOrNull

class EsDeStaticImagePaint(
    val modifier: Modifier,
    val alignment: Alignment,
    val contentScale: ContentScale,
    val colorFilter: ColorFilter?,
    val filterQuality: FilterQuality,
)

/** Places and styles an image using its fitted size and the theme's origin. */
fun esDeStaticImagePaint(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    area: EsDeStaticImageArea,
    intrinsic: Pair<Float, Float>?,
): EsDeStaticImagePaint {
    val fitted = intrinsic?.let {
        esDeImageFittedSize(area.width, area.height, it.first, it.second, area.fit, viewWidth.value, viewHeight.value)
    }
    val width = (fitted?.first ?: area.width).dp
    val height = (fitted?.second ?: area.height).dp
    val (x, y) = positionOf(element, viewWidth, viewHeight, width, height)
    val radiusProperty = if (element.type == "video") "imageCornerRadius" else "cornerRadius"
    val cornerRadius = ((element.floatOrNull(radiusProperty) ?: 0f) * viewWidth.value).dp
    val modifier = Modifier.absoluteOffset(x, y).size(width, height).esDeRotation(element)
        .let { if (cornerRadius > 0.dp) it.clip(RoundedCornerShape(cornerRadius)) else it }
    val tint = element.valueOrNull<EsDeThemeValue.Color>("color")?.let(::colorOf)
    val brightness = (element.floatOrNull("brightness") ?: 0f).coerceIn(-2f, 2f)
    val saturation = (element.floatOrNull("saturation") ?: 1f).coerceIn(0f, 1f)
    val cropProperty = if (element.type == "video" && element.pairOrNull("imageCropPos") != null) "imageCropPos" else "cropPos"
    return EsDeStaticImagePaint(
        modifier = modifier,
        alignment = esDeCropAlignment(element, cropProperty),
        contentScale = when (area.fit) {
            EsDeImageFit.STRETCH -> ContentScale.FillBounds
            EsDeImageFit.FIT -> ContentScale.Fit
            EsDeImageFit.CROP -> ContentScale.Crop
        },
        colorFilter = esDeImageColorFilter(tint, saturation, brightness, dimming = 1f),
        filterQuality = esDeFilterQuality(element) ?: FilterQuality.Low,
    )
}

fun esDeFilterQuality(element: EsDeThemeElement, property: String = "interpolation"): FilterQuality? =
    when (element.valueOrNull<EsDeThemeValue.Str>(property)?.value) {
        "nearest" -> FilterQuality.None
        "linear" -> FilterQuality.Low
        else -> null
    }

/**
 * Real `cropPos`/`imageCropPos` as a Compose alignment for a cropped
 * image. [esDeCropBias] carries the conversion and its citation; this is
 * the element-level lookup, with ES-DE's own centred default when the
 * theme declares nothing.
 */
fun esDeCropAlignment(element: EsDeThemeElement, property: String): Alignment {
    val cropPos = element.pairOrNull(property) ?: return Alignment.Center
    return BiasAlignment(
        horizontalBias = esDeCropBias(cropPos.x),
        verticalBias = esDeCropBias(cropPos.y),
    )
}

/**
 * Real `rotation` / `rotationOrigin` (and, where the element type has
 * them, `flipHorizontal` / `flipVertical`) for ANY element type.
 *
 * Rotation is a `GuiComponent` property, read by
 * `GuiComponent::applyTheme` (GuiComponent.cpp:382-385) for every one of
 * the sixteen element types and applied by `GuiComponent::getTransform`
 * (:305-315), which every component's own `render` multiplies its matrix
 * by. droidtop applied it on the `image` and `animation` paths only, so a
 * rotated `text`, `datetime`, `clock`, `rating`, `badges`, `gamelistinfo`,
 * `helpsystem` or `systemstatus` element drew upright -- decaffe declares
 * `rotation` on ten elements, two of them clocks (its vertical side
 * clock, which read as horizontal).
 *
 * `rotationOrigin` is a SEPARATE property from `origin`, with its own real
 * default of 0.5 0.5 (GuiComponent.cpp:31) against `origin`'s 0 0, and it
 * is the pivot the rotation actually turns about (:311-312 offsets the
 * draw by `origin - rotationOrigin`, i.e. the two are independent).
 *
 * The pivot fraction is taken against the node this modifier wraps. For an
 * element with a background box that means the padded rect rather than the
 * bare text extent, a sub-pixel difference at the padding sizes real
 * themes use, and the alternative -- rotating the text without its own
 * background -- would be visibly wrong instead.
 *
 * Returns the receiver untouched when the theme declares none of the four,
 * so no `graphicsLayer` is allocated on the overwhelmingly common path.
 */
fun Modifier.esDeRotation(element: EsDeThemeElement): Modifier {
    val rotation = element.valueOrNull<EsDeThemeValue.FloatValue>("rotation")?.value ?: 0f
    val flipHorizontal = element.valueOrNull<EsDeThemeValue.Bool>("flipHorizontal")?.value ?: false
    val flipVertical = element.valueOrNull<EsDeThemeValue.Bool>("flipVertical")?.value ?: false
    if (rotation == 0f && !flipHorizontal && !flipVertical) return this
    val pivot = element.valueOrNull<EsDeThemeValue.Pair>("rotationOrigin")
        ?.let { EsDeThemeValue.Pair(it.x.coerceIn(0f, 1f), it.y.coerceIn(0f, 1f)) }
        ?: EsDeThemeValue.Pair(0.5f, 0.5f)
    return this.graphicsLayer {
        transformOrigin = TransformOrigin(pivot.x, pivot.y)
        rotationZ = rotation
        scaleX = if (flipHorizontal) -1f else 1f
        scaleY = if (flipVertical) -1f else 1f
    }
}

/**
 * Real ES-DE image color pipeline, in its own real order -- read
 * straight off ES-DE's own `core.glsl` fragment shader, which applies
 * brightness (`rgb += 0.3 * brightness`), then saturation (luma-weighted
 * 0.299/0.587/0.114 mix), then the color shift as a MULTIPLY, then
 * dimming as a further multiply. Folded into one `ColorMatrix` here
 * because Compose applies a single filter per draw; the brightness
 * offset survives the saturation step unchanged (saturation maps a grey
 * vector to itself), so it only needs scaling by the shift and dimming.
 *
 * Replaces a pair of earlier approximations: a `ColorFilter.tint` that
 * REPLACED rather than modulated an image's color, and an
 * "unfocusedItemSaturation lowers alpha by 15%" alpha hack.
 */
fun esDeImageColorFilter(
    shift: Color?,
    saturation: Float,
    brightness: Float,
    dimming: Float,
): ColorFilter? {
    val shiftR = shift?.red ?: 1f
    val shiftG = shift?.green ?: 1f
    val shiftB = shift?.blue ?: 1f
    val shiftA = shift?.alpha ?: 1f
    if (saturation == 1f && brightness == 0f && dimming == 1f &&
        shiftR == 1f && shiftG == 1f && shiftB == 1f && shiftA == 1f
    ) {
        return null
    }
    val kR = shiftR * dimming
    val kG = shiftG * dimming
    val kB = shiftB * dimming
    val lumaR = 0.299f
    val lumaG = 0.587f
    val lumaB = 0.114f
    val s = saturation
    val inv = 1f - s
    // ColorMatrix offsets are on a 0-255 scale in Compose, the same as
    // Android's own ColorMatrix.
    val offset = 0.3f * brightness * 255f
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                kR * (s + inv * lumaR), kR * inv * lumaG, kR * inv * lumaB, 0f, offset * kR,
                kG * inv * lumaR, kG * (s + inv * lumaG), kG * inv * lumaB, 0f, offset * kG,
                kB * inv * lumaR, kB * inv * lumaG, kB * (s + inv * lumaB), 0f, offset * kB,
                0f, 0f, 0f, shiftA, 0f,
            ),
        ),
    )
}
