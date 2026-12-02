package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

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
    val previousFocus = remember { FocusRequester() }
    val nextFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    var previousFocused by remember { mutableStateOf(false) }
    var nextFocused by remember { mutableStateOf(false) }
    var refreshFocused by remember { mutableStateOf(false) }
    var targetFocus by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(targetFocus) {
        val target = targetFocus ?: return@LaunchedEffect
        if (!requestFocusWhenAttached(target, "Screenshot gallery")) {
            requestFocusWhenAttached(closeFocus, "Screenshot gallery Close")
        }
        targetFocus = null
    }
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
                            ShellChip(
                                "Previous",
                                modifier = Modifier.focusRequester(previousFocus).onFocusChanged { previousFocused = it.isFocused },
                                enabled = visiblePosition > 0,
                                onClick = {
                                    if (visiblePosition == 1 && previousFocused) targetFocus = nextFocus
                                    select(visiblePosition - 1)
                                },
                            )
                            ShellChip(
                                "Next",
                                modifier = Modifier.focusRequester(nextFocus).onFocusChanged { nextFocused = it.isFocused },
                                enabled = visiblePosition < images.lastIndex,
                                onClick = {
                                    if (visiblePosition + 1 == images.lastIndex && nextFocused) targetFocus = previousFocus
                                    select(visiblePosition + 1)
                                },
                            )
                        }
                        renderImage(current, label)
                    }
                }
            }
        },
        confirmButton = { ShellChip("Close", modifier = Modifier.focusRequester(closeFocus), onClick = onClose) },
        dismissButton = {
            ShellChip(
                if (loading || images != null) "Refresh" else "Try again",
                modifier = Modifier.onFocusChanged { refreshFocused = it.isFocused },
                enabled = !loading,
                onClick = {
                    if (refreshFocused) targetFocus = closeFocus
                    onRefresh()
                },
            )
        },
    )
}
