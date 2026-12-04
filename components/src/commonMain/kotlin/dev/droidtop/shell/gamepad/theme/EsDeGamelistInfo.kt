package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue

/** Draws the theme's total game and favorite count for the current system. */
@Composable
fun EsDeThemedGamelistInfo(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    gameCount: Int,
    favoriteCount: Int,
    fontFamily: FontFamily?,
) {
    if (gameCount <= 0) return
    val text = if (favoriteCount > 0) "${gameCount} games  ♥ $favoriteCount" else "${gameCount} games"

    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    val color = element.valueOrNull<EsDeThemeValue.Color>("color")?.let { colorOf(it) } ?: Color.White
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.035f
    val fontSizeDp = (fontSizeFraction * esDeFontScreenSize(viewWidth, viewHeight).value).dp

    EsDeAlignedTextBlock(
        element = element,
        fontFamily = fontFamily,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        text = text,
        color = color.copy(alpha = color.alpha * opacity),
        fontSizeSp = with(LocalDensity.current) { fontSizeDp.toSp() },
    )
}
