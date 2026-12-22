package dev.droidtop.shell.gamepad

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.droidtop.library.settings.JobIcon
import dev.droidtop.ui.shared.LocalUiGlyphs

/**
 * The compact status (owner, 2026-11-05, mytop-project/tracker#886; docs/DESIGN-LANGUAGE.md "Status is an icon and a
 * value"): what a job does as an icon (the program's [dev.droidtop.ui.shared.UiGlyphs.job]), its words for a
 * screen reader.
 */
@Composable
fun JobIconGlyph(icon: JobIcon, tint: Color, modifier: Modifier = Modifier) {
    Icon(LocalUiGlyphs.current.job(icon), contentDescription = icon.words, tint = tint, modifier = modifier)
}
