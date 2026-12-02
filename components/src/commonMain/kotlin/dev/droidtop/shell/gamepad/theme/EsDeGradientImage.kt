package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.strOrNull

/** Resolves ES-DE's image color gradient, horizontal when no axis is named. */
fun esDeImageGradient(element: EsDeThemeElement): Brush? {
    val axis = element.strOrNull("gradientType")
    val start = element.valueOrNull<EsDeThemeValue.Color>("color")?.let(::colorOf) ?: return null
    val end = element.valueOrNull<EsDeThemeValue.Color>("colorEnd")?.let(::colorOf)
    if (axis == null && end == null) return null
    val colors = listOf(start, end ?: start.copy(alpha = 0f))
    return if (axis == "vertical") Brush.verticalGradient(colors) else Brush.horizontalGradient(colors)
}

@Composable
fun EsDeGradientImage(
    brush: Brush,
    x: Dp,
    y: Dp,
    width: Dp,
    height: Dp,
    opacity: Float,
    path: String?,
    image: @Composable (String, Modifier) -> Unit,
) {
    val modifier = Modifier.absoluteOffset(x, y).size(width, height).graphicsLayer { alpha = opacity }
    if (path == null) {
        Box(modifier.background(brush))
    } else {
        image(path, modifier.drawWithContent {
            drawContent()
            drawRect(brush = brush, blendMode = BlendMode.Modulate)
        })
    }
}

fun positionOf(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    width: Dp = 0.dp,
    height: Dp = 0.dp,
): kotlin.Pair<Dp, Dp> {
    val pos = element.valueOrNull<EsDeThemeValue.Pair>("pos") ?: EsDeThemeValue.Pair(0f, 0f)
    val origin = element.valueOrNull<EsDeThemeValue.Pair>("origin") ?: EsDeThemeValue.Pair(0f, 0f)
    val x = viewWidth * pos.x - width * origin.x
    val y = viewHeight * pos.y - height * origin.y
    return x to y
}

/**
 * [EsDeThemeValue.Color.argbLikeRgba] is packed RRGGBBAA (same layout as ES-DE's own getHexColor). Compose's Color
 * wants ARGB, so the channels need reordering, not just a straight reinterpret. Internal: EsDeSystemListView shares
 * this exact conversion (one job, one implementation).
 */
fun colorOf(value: EsDeThemeValue.Color): Color {
    val rgba = value.argbLikeRgba
    val r = (rgba shr 24) and 0xFF
    val g = (rgba shr 16) and 0xFF
    val b = (rgba shr 8) and 0xFF
    val a = rgba and 0xFF
    return Color(red = r.toInt(), green = g.toInt(), blue = b.toInt(), alpha = a.toInt())
}
