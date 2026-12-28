package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.ChoiceItem

@Composable
internal fun PermissionReviewHeading(title: String) {
    Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 5.dp).semantics { heading() })
}

/**
 * A full-width consent review card. The three labels are a preview of the
 * exact choice picker. Touch or A opens that picker; directions never write
 * grants, and only the chosen option invokes the existing host callback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PermissionReviewCard(item: ChoiceItem, selected: Boolean, onChoose: () -> Unit, onInfo: () -> Unit) {
    val review = requireNotNull(item.permissionReview)
    val words = permissionReviewWords(item.currentLabel() ?: review.savedChoice, review.effective)
    Column(
        Modifier.fillMaxWidth().gamingMenuRowFrame(selected = selected, minHeight = 88.dp, ownScrollKeeping = true)
            .padRow(onClick = onChoose, onLongClick = onInfo)
            .semantics(mergeDescendants = true) {
                stateDescription = words.state
            }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(item.title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        item.subtitle?.let { Text(it, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium) }
        Text(words.effective, color = MenuTokens.OnSurface,
            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(listOfNotNull(review.savedChoice, review.explanation).joinToString(" · "),
            color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item.options.forEach { option ->
                val current = option.value == item.current
                Text(option.label, color = MenuTokens.OnSurface,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.background(if (current) MenuTokens.SurfaceSelected else MenuTokens.Surface, Corners.Icon)
                        .border(if (current) 2.dp else 1.dp,
                            if (current) MenuTokens.Accent else MenuTokens.OnSurfaceMuted.copy(alpha = 0.35f), Corners.Icon)
                        .padding(horizontal = 12.dp, vertical = 7.dp))
            }
            Text(words.choose, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.CenterVertically).padding(horizontal = 4.dp, vertical = 7.dp))
        }
    }
}
