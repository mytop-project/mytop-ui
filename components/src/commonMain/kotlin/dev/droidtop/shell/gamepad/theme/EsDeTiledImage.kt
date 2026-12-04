package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.esDeTilePhaseOffset
import dev.droidtop.library.theme.strOrNull

/** Repeats one tile across the image box with the theme's alignment and tint. */
@Composable
fun EsDeTiledImage(
    element: EsDeThemeElement,
    tile: ImageBitmap,
    placement: Modifier,
    opacity: Float,
    colorFilter: ColorFilter?,
    tileWidthPx: Float = tile.width.toFloat(),
    tileHeightPx: Float = tile.height.toFloat(),
) {
    val brush = remember(tile) { ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)) }
    val alignRight = element.strOrNull("tileHorizontalAlignment") == "right"
    val alignBottom = element.strOrNull("tileVerticalAlignment") == "bottom"
    val scaleX = tileWidthPx / tile.width
    val scaleY = tileHeightPx / tile.height
    Box(placement.clipToBounds().drawBehind {
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
            val width = size.width / scaleX
            val height = size.height / scaleY
            val x = esDeTilePhaseOffset(width, tile.width.toFloat(), alignRight)
            val y = esDeTilePhaseOffset(height, tile.height.toFloat(), alignBottom)
            drawRect(brush, Offset(x, y), Size(width - x, height - y), opacity, colorFilter = colorFilter)
        }
    })
}

/**
 * Real ES-DE tile sizing, transcribed from ImageComponent.cpp:653-673
 * (the theme parse) and ImageComponent.cpp:838-850 (the fallbacks):
 *
 *  - `tileSize` is a fraction of the PARENT's size
 *    (ImageComponent.cpp:525-527 -- for a top-level themed element that
 *    parent is the view itself), which is why this takes it already
 *    resolved to pixels.
 *  - A `tileSize` of exactly 0 0 is rejected outright and turns tiling
 *    off (ImageComponent.cpp:657-663), which is what null means here.
 *  - No `tileSize` at all means the texture's own intrinsic size
 *    (ImageComponent.cpp:838-842).
 *  - Exactly one zero component is derived from the other via the
 *    source's real aspect ratio (ImageComponent.cpp:845-850).
 *
 * `tileHorizontalAlignment`/`tileVerticalAlignment`
 * (ImageComponent.cpp:684-718) are applied separately, as a phase shift
 * of the repeating pattern -- see [dev.droidtop.library.theme.esDeTilePhaseOffset].
 */
fun esDeTileSize(
    declaredWidthPx: Float?,
    declaredHeightPx: Float?,
    sourceWidthPx: Float,
    sourceHeightPx: Float,
): kotlin.Pair<Float, Float>? {
    if (sourceWidthPx <= 0f || sourceHeightPx <= 0f) return null
    if (declaredWidthPx == 0f && declaredHeightPx == 0f) return null
    var width = declaredWidthPx ?: 0f
    var height = declaredHeightPx ?: 0f
    val ratio = sourceWidthPx / sourceHeightPx
    if (width == 0f && height == 0f) {
        width = sourceWidthPx
        height = sourceHeightPx
    } else if (width == 0f) {
        width = kotlin.math.round(height * ratio)
    } else if (height == 0f) {
        height = kotlin.math.round(width / ratio)
    }
    if (width <= 0f || height <= 0f) return null
    return width to height
}

/**
 * The inSampleSize a [sourceWidth] x [sourceHeight] image is decoded at for a [tileWidth] x [tileHeight] tile: the
 * largest power of two that still leaves the decoded image at least the tile's size on both axes, so the resample
 * to the tile only ever shrinks (no detail is lost that the tile would show). 1 for a tile as big as the source or
 * bigger. Pure.
 */
fun esDeTileSampleSize(sourceWidth: Int, sourceHeight: Int, tileWidth: Float, tileHeight: Float): Int {
    if (tileWidth <= 0f || tileHeight <= 0f) return 1
    var sample = 1
    while (sourceWidth / (sample * 2) >= tileWidth && sourceHeight / (sample * 2) >= tileHeight) sample *= 2
    return sample
}
