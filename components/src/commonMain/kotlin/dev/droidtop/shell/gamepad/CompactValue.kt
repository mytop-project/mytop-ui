package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * A status value ("1.2/3.4 GB", "12/40", "42%") in a box as wide as the widest value of its shape, right-aligned, so
 * the bar beside it keeps its length and nothing in the row moves while it counts. [style] should carry tabular
 * figures.
 */
@Composable
fun CompactValue(value: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val template = compactTemplate(value)
    val width = remember(template, style, density) { with(density) { measurer.measure(template, style).size.width.toDp() } }
    Box(modifier.width(width), contentAlignment = Alignment.CenterEnd) {
        Text(value, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

/**
 * The widest value of [value]'s shape, which its box is sized to: a size fraction reserves "8888 MB/888.8 GB", a count
 * fraction or a percent its own widest digits. Pure.
 */
internal fun compactTemplate(value: String): String = when {
    value.endsWith("%") -> "100%"
    value.any { it.isLetter() } -> "8888 MB/888.8 GB"
    '/' in value -> value.substringAfter('/').let { total -> "${"8".repeat(total.length)}/${"8".repeat(total.length)}" }
    else -> "8".repeat(value.length)
}
