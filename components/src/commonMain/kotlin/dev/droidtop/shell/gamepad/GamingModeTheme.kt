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
import dev.droidtop.lib.ui.tokens.ThemePalette

/** Applies the Gaming Mode palette and type scale to a full window. */
@Composable
fun GamingModeTheme(palette: ThemePalette, content: @Composable () -> Unit) {
    val componentPalette = remember(palette) { PaletteColors(palette) }
    val scheme = remember(componentPalette) { componentPalette.gamingColorScheme() }
    SideEffect { ComponentTheme.palette = componentPalette }
    GamingModeTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = scheme.background, content = content)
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
