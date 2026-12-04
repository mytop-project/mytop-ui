package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.droidtop.ui.shared.JobRing
import dev.droidtop.library.settings.JobLook

@Composable
fun GamingActivitySpot(
    description: String,
    fraction: Float,
    look: JobLook,
    running: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: @Composable (Modifier) -> Unit,
) {
    val colors = shellJobColors()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(32.dp)
            .semantics { contentDescription = description }
            .padRow(onClick = onOpen),
    ) {
        JobRing(fraction = fraction, look = look, colors = colors, size = 28.dp)
        glyph(Modifier.size(16.dp))
        if (running > 1) {
            Text(
                running.coerceAtMost(9).toString(),
                color = MenuTokens.OnSelected,
                style = TypeRole.supporting,
                modifier = Modifier.align(Alignment.TopEnd).background(MenuTokens.Selected, CircleShape).padding(horizontal = 3.dp),
            )
        }
    }
}
