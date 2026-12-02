package dev.droidtop.shell.gamepad.theme

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingThemeOperationsTest {
    @Test
    fun duplicateRequestsAreIgnoredUntilTheActiveRequestEnds() = runTest {
        val operations = GamingThemeOperations<String>()
        val started = CompletableDeferred<Unit>()
        val wait = CompletableDeferred<Unit>()
        val active = launch {
            operations.run("slate") {
                started.complete(Unit)
                wait.await()
            }
        }
        started.await()

        var calls = 0
        operations.run("slate") { calls++ }
        operations.run("decaffe") { calls++ }
        assertTrue(operations.isRunning("slate"))
        assertEquals(1, calls)

        active.cancelAndJoin()
        assertFalse(operations.isRunning("slate"))
        operations.run("slate") { calls++ }
        assertEquals(2, calls)
    }
}
