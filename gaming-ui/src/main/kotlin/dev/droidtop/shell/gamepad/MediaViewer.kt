package dev.droidtop.shell.gamepad

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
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
        AsyncImage(model = path, contentDescription = label, contentScale = ContentScale.Fit, modifier = modifier)
    }
}
