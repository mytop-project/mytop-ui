package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import coil3.compose.AsyncImage
import dev.droidtop.library.LibraryEntry

@Composable
internal fun LaunchScreen(entry: LibraryEntry, via: String? = null) {
    val view = LocalView.current
    val origin = remember(entry.id) { FloodOrigin.takeLaunch() }
    GamingLaunchFeedback(
        presentation = GamingLaunchPresentation(entry.id, entry.title, via, origin),
        screenOrigin = { screenRect(it, view).topLeft },
        background = Modifier.groundBackground(),
        artwork = { modifier, scale ->
            entry.artworkUri?.let { art ->
                AsyncImage(model = art, contentDescription = null, contentScale = scale, modifier = modifier)
            }
        },
    )
}
