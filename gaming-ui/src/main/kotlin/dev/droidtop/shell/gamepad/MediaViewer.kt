package dev.droidtop.shell.gamepad

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound

/** Android image and Back handling for the shared fullscreen media browser. */
@Composable
internal fun MediaViewer(title: String, media: List<Pair<String, String>>, onClose: () -> Unit) {
    if (media.isEmpty()) return
    BackHandler { onClose() }
    GamingMediaViewer(
        title = title,
        images = media,
        imageKey = { it.second },
        imageLabel = { it.first },
        onClose = onClose,
        background = Modifier.groundBackground(),
        onMove = { EsDeNavigationSounds.play(UiSound.MOVE) },
    ) { (_, path), label, modifier ->
        var failed by remember(path) { mutableStateOf(false) }
        var attempt by remember(path) { mutableIntStateOf(0) }
        if (failed) {
            GamingMediaLoadFailure(
                message = "Could not display this image.",
                actionLabel = "Retry image",
                modifier = modifier,
                onRetry = {
                    failed = false
                    attempt++
                },
            )
        } else key(path, attempt) {
            AsyncImage(
                model = path,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = modifier,
                onError = { failed = true },
            )
        }
    }
}
