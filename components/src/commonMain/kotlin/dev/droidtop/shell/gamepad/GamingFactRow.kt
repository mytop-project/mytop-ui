package dev.droidtop.shell.gamepad

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.droidtop.shell.gamepad.pc.GamingPageFact

/** The content-sized width shared by the value cells in one list. */
val LocalValueColumnWidth = compositionLocalOf<Dp?> { null }

@Composable
fun rememberGamingValueColumnWidth(values: List<String>): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyMedium
    val density = LocalDensity.current
    return remember(values, style, density) {
        val widest = values.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0
        with(density) { widest.toDp() }.coerceIn(MenuTokens.ValueColumnMinWidth, MenuTokens.ValueColumnMaxWidth)
    }
}

@Composable
fun GamingRowTitle(title: String, modifier: Modifier = Modifier, danger: Boolean = false, maxLines: Int = 2) {
    Text(
        title,
        color = if (danger) MenuTokens.NoticeDanger else MenuTokens.OnSurface,
        fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun GamingRowValue(value: String, ink: Color, maxLines: Int, path: Boolean, modifier: Modifier = Modifier) {
    Text(
        value,
        color = ink,
        style = TypeRole.value,
        textAlign = TextAlign.End,
        maxLines = if (path) 1 else maxLines,
        overflow = if (path) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun GamingFactRow(title: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = MenuTokens.RowSpacing / 2),
        horizontalArrangement = Arrangement.spacedBy(Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GamingRowTitle(title, Modifier.weight(1f))
        val width = LocalValueColumnWidth.current
        GamingRowValue(
            value, MenuTokens.Value, maxLines = 2, path = false,
            modifier = if (width == null) Modifier.weight(1f) else Modifier.widthIn(min = width, max = width),
        )
    }
}

/** Store metadata in the order used by the Details tab. */
fun gamingMetadataFacts(
    developer: String? = null,
    publisher: String? = null,
    released: String? = null,
    genre: String? = null,
    series: String? = null,
    rating: String? = null,
): List<Pair<String, String>> = listOf(
    "Developer" to developer,
    "Publisher" to publisher,
    "Released" to released,
    "Genre" to genre,
    "Series" to series,
    "Rating" to rating,
).mapNotNull { (label, value) -> value?.takeIf { it.isNotBlank() }?.let { label to it } }

@Composable
fun GamingRowSubtitle(text: String, maxLines: Int) {
    Text(
        text,
        color = MenuTokens.OnSurfaceMuted,
        style = MaterialTheme.typography.bodySmall,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A detail fact can follow the shell cursor or use native Compose focus. */
@Composable
fun GamingDetailFactRow(
    fact: GamingPageFact<*>,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    showFullDescription: Boolean = false,
    useComposeFocus: Boolean = false,
) {
    val window = LocalShellWindow.current
    var focused by remember { mutableStateOf(false) }
    val highlighted = if (useComposeFocus) focused else selected
    val interaction = when {
        onSelect == null -> Modifier
        useComposeFocus -> Modifier.onFocusChanged { focused = it.isFocused }.clickable(onClick = onSelect)
        else -> Modifier.padRow(onClick = onSelect)
    }
    Row(
        modifier = Modifier.gamingMenuRowFrame(highlighted, ownScrollKeeping = onSelect != null && !useComposeFocus)
            .then(interaction)
            .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
            GamingRowTitle(fact.title)
            fact.subtitle?.let { description ->
                if (showFullDescription) {
                    SelectionContainer { GamingRowSubtitle(description, maxLines = Int.MAX_VALUE) }
                } else {
                    GamingRowSubtitle(description, maxLines = 2)
                }
            }
        }
        fact.value?.let { value ->
            val width = LocalValueColumnWidth.current
            GamingRowValue(
                value, if (highlighted) MenuTokens.OnSurface else MenuTokens.Value,
                maxLines = MenuTokens.ValueMaxLines, path = false,
                modifier = if (width == null) Modifier else Modifier.widthIn(min = width, max = width),
            )
        }
    }
}
