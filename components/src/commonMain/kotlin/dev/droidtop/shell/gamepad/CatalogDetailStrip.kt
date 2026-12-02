package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified

/**
 * The detail strip under a page's list (the PC game page's facts): the
 * selected row's whole text (title and value when the row had to cut
 * them, and its full summary), in a fixed-height area so the list above
 * never changes size. Four lines of the summary type scale; Y opens the
 * Info sheet for more. Settings uses it with [lines] = 3 for the selected
 * row's explanation (docs/SPEC.md "Settings layout").
 */
@Composable
fun CatalogDetailStrip(text: String, lines: Int = 4) {
    val density = LocalDensity.current
    val style = MaterialTheme.typography.bodySmall
    val lineHeight = with(density) {
        (if (style.lineHeight.isSpecified) style.lineHeight else style.fontSize * 1.4f).toDp()
    }
    Text(
        text,
        color = MenuTokens.OnSurfaceMuted,
        style = style,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .height(lineHeight * lines + 16.dp)
            .padding(horizontal = LocalShellWindow.current.edgePadding, vertical = 8.dp),
    )
}
