package dev.droidtop.shell.gamepad.theme

import kotlin.test.assertEquals
import kotlin.test.Test

/**
 * [shortestCamOffsetStep] is real ES-DE's wraparound "shortest path"
 * logic (`CarouselComponent::onCursorChanged`'s `posMax` handling):
 * stepping off either end of a looping carousel should animate one step
 * further in the direction of travel, not dart back across the whole
 * list to the wrapped index (owner, on the RP5 console, 2026-09-25: "it
 * cycles back to the beginning, but by darting back, not continuing to
 * go forward").
 */
class ShortestCamOffsetStepTest {

    @Test
    fun anOrdinaryForwardStepInTheMiddleOfTheListIsPlusOne() {
        assertEquals(4f, shortestCamOffsetStep(from = 3f, toIndex = 4, entryCount = 10), 0f)
    }

    @Test
    fun anOrdinaryBackwardStepInTheMiddleOfTheListIsMinusOne() {
        assertEquals(2f, shortestCamOffsetStep(from = 3f, toIndex = 2, entryCount = 10), 0f)
    }

    @Test
    fun steppingForwardOffTheLastItemContinuesForwardPastEntrycount() {
        // 10 items, cursor was on index 9, steps forward and wraps to
        // index 0: the old code would have animated 9f down to 0f (a
        // 9-item dart backward). The real step is +1, into 10, which the
        // render layer reduces to index 0 by modulo.
        assertEquals(10f, shortestCamOffsetStep(from = 9f, toIndex = 0, entryCount = 10), 0f)
    }

    @Test
    fun steppingBackwardOffTheFirstItemContinuesBackwardPastZero() {
        assertEquals(-1f, shortestCamOffsetStep(from = 0f, toIndex = 9, entryCount = 10), 0f)
    }

    @Test
    fun camoffsetKeepsGrowingAcrossRepeatedForwardWraps() {
        // Three full laps forward, one step at a time, on a 4-item list.
        var pos = 0f
        var index = 0
        repeat(12) {
            index = (index + 1) % 4
            pos = shortestCamOffsetStep(from = pos, toIndex = index, entryCount = 4)
        }
        assertEquals(12f, pos, 0f)
    }

    @Test
    fun camoffsetKeepsShrinkingAcrossRepeatedBackwardWraps() {
        var pos = 0f
        var index = 0
        repeat(12) {
            index = (index - 1 + 4) % 4
            pos = shortestCamOffsetStep(from = pos, toIndex = index, entryCount = 4)
        }
        assertEquals(-12f, pos, 0f)
    }

    @Test
    fun aSingleItemNeverMoves() {
        assertEquals(5f, shortestCamOffsetStep(from = 5f, toIndex = 0, entryCount = 1), 0f)
    }

    @Test
    fun anEmptyListNeverMoves() {
        assertEquals(2f, shortestCamOffsetStep(from = 2f, toIndex = 0, entryCount = 0), 0f)
    }

    @Test
    fun twoItemsStepByExactlyOneEitherDirection() {
        // Both directions reach the same on-screen index (0 and 2 are
        // both "index 0" modulo 2); either is a correct shortest step,
        // and this fixes the tie-break so it stays deterministic.
        assertEquals(1f, shortestCamOffsetStep(from = 0f, toIndex = 1, entryCount = 2), 0f)
        assertEquals(2f, shortestCamOffsetStep(from = 1f, toIndex = 0, entryCount = 2), 0f)
    }
}
