package dev.droidtop.shell.gamepad.pc

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

/**
 * mytop-project/tracker#884: typing "Stardew" into PC Games' search narrowed the grid behind the panel on every key, and
 * on the rig the UI thread stalled and dropped keys. The grid now follows once the text rests.
 */
class GridFollowTest {
    @Test
    fun aRunOfKeysNarrowsTheGridOnceToTheLastTextAfterItRests() {
        val follow = GridFollow(restMs = 300)
        var applied = 0
        // "Stardew" typed by adb: one key every 20 ms, each asking again after the rest.
        "Stardew".indices.forEach { i ->
            val now = i * 20L
            follow.typed("Stardew".substring(0, i + 1), now)
            // A check fired by an earlier key, while keys still come, applies nothing.
            follow.due(now)?.let { applied++ }
        }
        assertEquals(0, applied)
        assertEquals("Stardew", follow.due(6 * 20L + 300))
        assertNull(follow.due(10_000), "applied once")
    }

    @Test
    fun closingThePanelAppliesTheTextStillWaitingAtOnce() {
        val follow = GridFollow(restMs = 300)
        follow.typed("Sta", 0)
        assertEquals("Sta", follow.flush())
        assertNull(follow.flush())
        assertNull(follow.due(10_000))
    }

    @Test
    fun nothingTypedAppliesNothing() {
        val follow = GridFollow()
        assertNull(follow.due(10_000))
        assertNull(follow.flush())
    }
}
