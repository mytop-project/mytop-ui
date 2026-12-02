package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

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
        GamingRowValue(value, MenuTokens.Value, maxLines = 2, path = false, modifier = Modifier.weight(1f))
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
