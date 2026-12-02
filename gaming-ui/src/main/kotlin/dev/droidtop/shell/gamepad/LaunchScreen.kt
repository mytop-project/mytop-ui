package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import coil3.compose.AsyncImage

internal data class AndroidLaunchFeedback(
    val presentation: GamingLaunchPresentation,
    val artworkUri: String?,
)

@Composable
internal fun LaunchScreen(launch: AndroidLaunchFeedback) {
    val view = LocalView.current
    GamingLaunchFeedback(
        presentation = launch.presentation,
        screenOrigin = { screenRect(it, view).topLeft },
        background = Modifier.groundBackground(),
        artwork = { modifier, scale ->
            launch.artworkUri?.let { art ->
                AsyncImage(model = art, contentDescription = null, contentScale = scale, modifier = modifier)
            }
        },
    )
}
