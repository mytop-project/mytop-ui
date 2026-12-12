package dev.droidtop.shell.gamepad

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.mediaForImageTypes
import dev.droidtop.library.settings.ScreensaverContent
import dev.droidtop.library.settings.ScreensaverLook
import dev.droidtop.library.settings.ScreensaverPrefs
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun Screensaver(entries: List<LibraryEntry>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val look by remember(context) { ScreensaverPrefs.lookChanges(context) }.collectAsState(initial = ScreensaverLook())
    val slides by produceState<List<GamingScreensaverSlide>?>(null, entries, look.content) {
        value = when (look.content) {
            ScreensaverContent.COVERS -> entries.mapNotNull { entry ->
                entry.artworkUri?.let { GamingScreensaverSlide(entry.title, it.toString()) }
            }
            ScreensaverContent.SCREENSHOTS -> withContext(Dispatchers.IO) {
                entries.asSequence()
                    .mapNotNull { entry ->
                        entry.mediaForImageTypes(listOf("screenshot"))?.let { GamingScreensaverSlide(entry.title, it) }
                    }
                    .take(MAX_SCREENSHOTS)
                    .toList()
            }
            else -> null
        }
    }
    GamingScreensaver(
        look = look,
        slides = slides,
        nowMillis = System::currentTimeMillis,
        formatClock = { DateFormat.getTimeFormat(context).format(Date(it)) },
        onDismiss = onDismiss,
        ground = Modifier.groundBackground(),
    ) { media, modifier, onUnavailable ->
        AsyncImage(
            model = media,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
            onError = { onUnavailable() },
        )
    }
}

private const val MAX_SCREENSHOTS = 200
