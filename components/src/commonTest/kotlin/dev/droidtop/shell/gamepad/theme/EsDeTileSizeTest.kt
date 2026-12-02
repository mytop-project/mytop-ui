package dev.droidtop.shell.gamepad.theme

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

/**
 * Checks for the real ES-DE `tile`/`tileSize` rules. Expected values are
 * derived by hand from `ImageComponent::applyTheme()` (lines 653-673) and
 * `ImageComponent::resize()` (lines 838-850) in real ES-DE's own source,
 * cited per test.
 */
class EsDeTileSizeTest {

    /** ImageComponent.cpp:838-842 -- no tileSize means the texture's own pixel size. */
    @Test
    fun noDeclaredTileSizeUsesTheSourcesIntrinsicSize() {
        val tile = esDeTileSize(null, null, 32f, 16f)
        assertEquals(32f, tile!!.first, 0.001f)
        assertEquals(16f, tile.second, 0.001f)
    }

    /** ImageComponent.cpp:657-663 -- an explicit 0 0 turns tiling off entirely. */
    @Test
    fun aZeroByZeroTileSizeDisablesTiling() {
        assertNull(esDeTileSize(0f, 0f, 32f, 16f))
    }

    /** ImageComponent.cpp:845-848 -- a zero WIDTH is derived from the height via the source aspect ratio. */
    @Test
    fun zeroWidthIsDerivedFromTheHeight() {
        val tile = esDeTileSize(0f, 40f, 32f, 16f)
        // ratio 32/16 = 2 -> round(40 * 2) = 80.
        assertEquals(80f, tile!!.first, 0.001f)
        assertEquals(40f, tile.second, 0.001f)
    }

    /** ImageComponent.cpp:849-850 -- and a zero HEIGHT from the width. */
    @Test
    fun zeroHeightIsDerivedFromTheWidth() {
        val tile = esDeTileSize(80f, 0f, 32f, 16f)
        assertEquals(80f, tile!!.first, 0.001f)
        assertEquals(40f, tile.second, 0.001f)
    }

    /** Both components declared: used verbatim, no aspect correction. */
    @Test
    fun bothComponentsDeclaredAreUsedAsGiven() {
        val tile = esDeTileSize(50f, 90f, 32f, 16f)
        assertEquals(50f, tile!!.first, 0.001f)
        assertEquals(90f, tile.second, 0.001f)
    }

    /** An undecodable or degenerate source can't be tiled at all. */
    @Test
    fun aDegenerateSourceSizeIsRejected() {
        assertNull(esDeTileSize(10f, 10f, 0f, 0f))
    }

    /** mytop-project/tracker#733: a 2000 px cover tiled at 200 px is decoded at an eighth, still covering the tile. */
    @Test
    fun aBigSourceIsSampledDownToTheLargestPowerOfTwoThatStillCoversTheTile() {
        assertEquals(8, esDeTileSampleSize(2000, 2000, 200f, 200f))
        // 2000 / 16 = 125 would be smaller than the tile.
        assertEquals(4, esDeTileSampleSize(2000, 2000, 300f, 300f))
    }

    @Test
    fun theTighterAxisDecidesTheSample() {
        // Width alone would allow 8; the height (1000 / 4 = 250 < 300) holds it at 2.
        assertEquals(2, esDeTileSampleSize(2000, 1000, 200f, 300f))
    }

    @Test
    fun aTileAsBigAsTheSourceOrBiggerIsDecodedWhole() {
        assertEquals(1, esDeTileSampleSize(32, 16, 32f, 16f))
        assertEquals(1, esDeTileSampleSize(32, 16, 64f, 64f))
        assertEquals(1, esDeTileSampleSize(32, 16, 0f, 16f))
    }
}
