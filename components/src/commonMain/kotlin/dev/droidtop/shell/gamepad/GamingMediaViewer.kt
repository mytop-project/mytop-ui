package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.ui.shared.holdKeyFocus

/** Full-page Gaming Mode media browser. Hosts provide loading, artwork and window behavior. */
@Composable
fun <Image> GamingMediaViewer(
    title: String,
    images: List<Image>?,
    imageKey: (Image) -> Any,
    imageLabel: (Image) -> String,
    onClose: () -> Unit,
    background: Modifier = Modifier.gamingThemeGround(),
    onMove: () -> Unit = {},
    onRefresh: (() -> Unit)? = null,
    unavailable: @Composable () -> Unit = {},
    renderImage: @Composable (Image, String, Modifier) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var selectedKey by remember { mutableStateOf<Any?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { requestFocusWhenAttached(focus, "Media viewer") }

    val items = images.orEmpty()
    fun visibleIndex(): Int {
        val retained = items.indexOfFirst { imageKey(it) == selectedKey }
        return if (retained >= 0) retained else index.coerceIn(0, items.lastIndex.coerceAtLeast(0))
    }
    val currentIndex = visibleIndex()
    val image = items.getOrNull(currentIndex)
    if (image != null) SideEffect {
        index = currentIndex
        selectedKey = imageKey(image)
    }

    fun act(action: GamepadAction, repeat: Boolean = false): Boolean = when (action) {
        GamepadAction.LEFT, GamepadAction.RIGHT -> if (items.size <= 1) false else {
            val at = visibleIndex()
            val next = at + if (action == GamepadAction.LEFT) -1 else 1
            val moved = when {
                next in items.indices -> next
                repeat -> at
                else -> (next + items.size) % items.size
            }
            if (moved != at) {
                index = moved
                selectedKey = imageKey(items[moved])
                onMove()
            }
            true
        }
        GamepadAction.B, GamepadAction.BACK -> {
            onClose()
            true
        }
        GamepadAction.Y -> onRefresh?.let { refresh ->
            refresh()
            true
        } ?: false
        else -> false
    }

    Box(
        modifier = Modifier.fillMaxSize().then(background)
            .holdKeyFocus(focus)
            .onPad { press -> act(press.action, press.repeat) },
        contentAlignment = Alignment.Center,
    ) {
        if (image == null) {
            unavailable()
        } else {
            renderImage(image, imageLabel(image), Modifier.fillMaxSize().padding(top = 56.dp, bottom = 72.dp))
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (image != null) {
                Text(
                    "${imageLabel(image)}  (${currentIndex + 1}/${items.size})",
                    color = MenuTokens.Value,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            GamingHintBar(
                hints = buildList {
                    if (items.size > 1) {
                        add(GamepadAction.LEFT to "Previous")
                        add(GamepadAction.RIGHT to "Next")
                    }
                    if (onRefresh != null) add(GamepadAction.Y to "Refresh")
                    add(GamepadAction.B to "Close")
                },
                background = Color.Transparent,
                press = { act(it) },
            )
        }
    }
}

/** Keeps a failed image actionable inside the viewer on either platform. */
@Composable
fun GamingMediaLoadFailure(
    message: String,
    actionLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.Sm),
        ) {
            Text(message, color = MenuTokens.OnSurface)
            ShellChip(actionLabel, onClick = onRetry)
        }
    }
}
