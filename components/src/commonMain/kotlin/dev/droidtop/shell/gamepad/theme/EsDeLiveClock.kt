package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import kotlin.time.Clock

/** Provides a common time source for themed clocks while their view is visible. */
@Composable
fun rememberEsDeClockEpochMillis(): State<Long> = produceState(Clock.System.now().toEpochMilliseconds()) {
    while (true) {
        delay(1_000)
        value = Clock.System.now().toEpochMilliseconds()
    }
}

private val strftimeToken = Regex("%[%A-Za-z]")

/** Replaces the theme's strftime tokens, preserving unknown tokens and other literal text. */
fun formatEsDeClock(format: String, localizedToken: (Char) -> String?): String =
    strftimeToken.replace(format) { match ->
        val token = match.value[1]
        if (token == '%') "%" else localizedToken(token) ?: match.value
    }
