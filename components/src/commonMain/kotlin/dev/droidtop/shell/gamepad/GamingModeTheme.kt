package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import dev.droidtop.lib.ui.tokens.ThemePalette

/** Applies the Gaming Mode palette and type scale to a full window. */
@Composable
fun GamingModeTheme(
    palette: ThemePalette,
    texture: Brush? = null,
    typography: Typography = DroidtopTypography,
    content: @Composable () -> Unit,
) {
    val componentPalette = remember(palette) { PaletteColors(palette) }
    val scheme = remember(componentPalette) { componentPalette.gamingColorScheme() }
    SideEffect { ComponentTheme.palette = componentPalette }
    GamingModeTheme(colorScheme = scheme, typography = typography) {
        Surface(
            modifier = Modifier.fillMaxSize().gamingGround { scheme.background to texture },
            color = Color.Transparent,
            contentColor = scheme.onBackground,
            content = content,
        )
    }
}

/** Applies a resolved Gaming Mode theme inside the host's own shell canvas. */
@Composable
fun GamingModeTheme(
    colorScheme: ColorScheme,
    typography: Typography = DroidtopTypography,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
}

/** Tints repeated theme art to the palette's ground color. */
fun Modifier.gamingGround(appearance: () -> Pair<Color, Brush?>): Modifier = drawBehind {
    val (ground, texture) = appearance()
    drawRect(ground)
    if (texture != null) {
        drawRect(texture, alpha = 0.6f, colorFilter = ColorFilter.tint(ground, BlendMode.Modulate))
    }
}

fun gamingTextureBrush(bitmap: ImageBitmap): Brush =
    ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
