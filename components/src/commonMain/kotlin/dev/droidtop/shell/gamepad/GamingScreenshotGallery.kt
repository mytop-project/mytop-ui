package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** The host supplies image rendering and refresh. The gallery owns selection and navigation. */
@Composable
fun <Image> GamingScreenshotGallery(
    images: List<Image>?,
    imageKey: (Image) -> String?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    status: @Composable () -> Unit,
    renderImage: @Composable (Image, String) -> Unit,
) {
    var position by remember { mutableIntStateOf(0) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    val found = selectedKey?.let { key -> images?.indexOfFirst { imageKey(it) == key } } ?: -1
    val visiblePosition = if (found >= 0) found else position.coerceAtMost((images?.lastIndex ?: 0).coerceAtLeast(0))
    val current = images?.getOrNull(visiblePosition)
    if (images != null) SideEffect {
        position = visiblePosition
        selectedKey = current?.let(imageKey)
    }
    fun select(index: Int) {
        position = index
        selectedKey = images?.getOrNull(index)?.let(imageKey)
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Screenshots") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.Sm),
            ) {
                when {
                    images == null -> status()
                    current == null -> Text("No screenshots are available on this computer.")
                    else -> {
                        val label = "Screenshot ${visiblePosition + 1} of ${images.size}"
                        Text(label)
                        if (images.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                            TextButton(enabled = visiblePosition > 0, onClick = { select(visiblePosition - 1) }) { Text("Previous") }
                            TextButton(enabled = visiblePosition < images.lastIndex, onClick = { select(visiblePosition + 1) }) { Text("Next") }
                        }
                        renderImage(current, label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = {
            TextButton(enabled = !loading, onClick = onRefresh) {
                Text(if (loading || images != null) "Refresh" else "Try again")
            }
        },
    )
}
