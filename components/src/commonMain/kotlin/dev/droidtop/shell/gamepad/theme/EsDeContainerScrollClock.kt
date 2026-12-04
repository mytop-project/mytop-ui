package dev.droidtop.shell.gamepad.theme

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Drives one container's elapsed-time clock. Real ES-DE feeds every
 * component a per-frame delta and each container keeps its own
 * accumulator (ScrollableContainer.cpp:204, TextComponent.cpp:732); this
 * is the same clock, restarted whenever [resetKey] changes -- which is
 * real ES-DE resetting every container and every scrolling text when the
 * cursor moves to another game (GamelistView.cpp:914-919).
 *
 * The frame loop only exists while there is actually something to
 * scroll. Text that fits its container must not move at all
 * (ScrollableContainer.cpp:207, TextComponent.cpp:724), and there is then
 * no reason to hold a frame callback open for it either.
 */
@Composable
fun EsDeContainerScrollClock(
    enabled: Boolean,
    resetKey: Any?,
    onElapsed: (Float) -> Unit,
) {
    LaunchedEffect(enabled, resetKey) {
        onElapsed(0f)
        if (!enabled) return@LaunchedEffect
        var elapsedMs = 0f
        var previousNanos = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { nanos ->
                elapsedMs += (nanos - previousNanos) / 1_000_000f
                previousNanos = nanos
                onElapsed(elapsedMs)
            }
        }
    }
}
