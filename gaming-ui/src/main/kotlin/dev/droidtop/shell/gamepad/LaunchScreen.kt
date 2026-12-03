package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import coil3.compose.AsyncImage

internal data class AndroidLaunchFeedback(
    val presentation: GamingLaunchPresentation,
    val artworkUri: String?,
)

@Composable
internal fun LaunchScreen(launch: AndroidLaunchFeedback, attempt: Int) {
    val view = LocalView.current
    GamingLaunchFeedback(
        presentation = launch.presentation,
        attempt = attempt,
        screenOrigin = { screenRect(it, view).topLeft },
        artworkCandidates = listOfNotNull(launch.artworkUri),
    ) { art, modifier, scale, onUnavailable ->
        AsyncImage(
            model = art,
            contentDescription = null,
            contentScale = scale,
            modifier = modifier,
            onError = { onUnavailable() },
        )
    }
}
