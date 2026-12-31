package dev.droidtop.components.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.droidtop.lib.ui.tokens.defaultGamingPalette
import dev.droidtop.shell.gamepad.ComponentTheme
import dev.droidtop.shell.gamepad.DroidtopTypography
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.LocalValueColumnWidth
import dev.droidtop.shell.gamepad.MenuHeader
import dev.droidtop.shell.gamepad.MenuRow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.PaletteColors
import dev.droidtop.shell.gamepad.ShellWindow
import dev.droidtop.shell.gamepad.input.PadModality

/**
 * The shared settings rows as CI screenshots them (`--forms-compact`, `--forms-wide`, each with `-light`): phone-width
 * touch panes at text sizes 100, 130 and 200 percent side by side, or one wide console pane driven by a controller,
 * in the built-in dark or light palette. Synthetic settings only.
 */
@Composable
internal fun FormsSample(compact: Boolean, light: Boolean) {
    LaunchedEffect(light) { ComponentTheme.palette = PaletteColors(defaultGamingPalette(light)) }
    LaunchedEffect(compact) { if (compact) PadModality.touched() else PadModality.padDriving() }
    MaterialTheme(typography = DroidtopTypography) {
        Row(Modifier.fillMaxSize().background(MenuTokens.Ground), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (compact) {
                for (scale in listOf(1f, 1.3f, 2f)) {
                    FormsPane(ShellWindow(360, 720, padPresent = false), scale, Modifier.width(360.dp).fillMaxHeight())
                }
            } else {
                FormsPane(ShellWindow(1280, 720, padPresent = true), 1f, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun FormsPane(window: ShellWindow, fontScale: Float, modifier: Modifier) {
    var brightness by remember { mutableIntStateOf(60) }
    var vibration by remember { mutableIntStateOf(1) }
    val vibrationWords = listOf("Off", "Gentle", "Strong", "Strongest")
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalShellWindow provides window,
        LocalDensity provides Density(density.density, fontScale),
        LocalValueColumnWidth provides MenuTokens.ValueColumnMinWidth,
    ) {
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(horizontal = window.edgePadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MenuHeader("Display and controls", "Text size ${(fontScale * 100).toInt()} percent")
            MenuRow(
                title = "Screen brightness",
                value = brightness.toString(),
                adjustable = true,
                sliderFraction = brightness / 100f,
                onClick = {},
                onAdjust = { brightness = (brightness + it * 5).coerceIn(0, 100) },
            )
            MenuRow(
                title = "Controller vibration",
                value = vibrationWords[vibration],
                adjustable = true,
                selected = true,
                onClick = {},
                onAdjust = { vibration = (vibration + it).coerceIn(0, vibrationWords.lastIndex) },
            )
            MenuRow(title = "Show button hints", switchOn = true, onClick = {})
            MenuRow(title = "Language", value = "English (United Kingdom)", chevron = true, onClick = {})
            Text(
                "Synthetic settings",
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}
