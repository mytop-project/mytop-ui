package dev.droidtop.shell.gamepad

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class GamingIdleTimerTest {
    @Test
    fun inputRestartsTheFullIdleInterval() = runTest {
        val timer = GamingIdleTimer()
        var idleCount = 0
        backgroundScope.launch { timer.collectIdle(2) { idleCount++ } }
        runCurrent()

        advanceTimeBy(1_500)
        timer.noteInput()
        runCurrent()
        advanceTimeBy(1_999)
        runCurrent()
        assertEquals(0, idleCount)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, idleCount)
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(1, idleCount)
    }

    @Test
    fun closingTheShellCancelsItsPendingIdleCallback() = runTest {
        val timer = GamingIdleTimer()
        var idleCount = 0
        val shell = backgroundScope.launch { timer.collectIdle(2) { idleCount++ } }
        runCurrent()
        advanceTimeBy(1_000)

        shell.cancel()
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(0, idleCount)
    }
}
