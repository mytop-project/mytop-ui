package dev.droidtop.shell.gamepad.pc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GamePagePresentationTest {
    @Test fun legacyDetailKeepsExactGeometry() {
        assertEquals(432 * 0.46f, gamingGameHeroHeight(432, false, true, false))
        assertEquals(768 * 0.30f, gamingGameHeroHeight(768, true, false, false))
        assertEquals(96f, gamingGameLogoHeight(180f, false))
    }

    @Test fun handheldHeroLeavesMoreRoomForControls() {
        val art = gamingGameHeroHeight(432, false, true, true)
        assertTrue(art < gamingGameHeroHeight(432, false, true, false))
        assertTrue(432f - art >= 250f)
        assertTrue(gamingGameLogoHeight(art, true) < 96f)
        assertTrue(gamingGameHeroHeight(432, false, false, true) < art)
    }

    @Test fun portraitAndShortViewportRemainBounded() {
        assertTrue(gamingGameHeroHeight(768, true, true, true) <= 768 * 0.30f)
        assertTrue(gamingGameHeroHeight(200, false, false, true) <= 200 * 0.46f)
        assertTrue(gamingGameHeroHeight(90, true, true, true) <= 90 * 0.46f)
    }

    @Test fun onlyRealProgressIsLabelled() {
        assertNull(gamingGameProgress(null))
        assertNull(gamingGameProgress(Float.NaN))
        assertNull(gamingGameProgress(Float.POSITIVE_INFINITY))
        assertNull(gamingGameProgress(-1f))
        assertNull(gamingGameProgress(1.1f))
        assertEquals(0f, gamingGameProgress(0f))
        assertEquals(.42f, gamingGameProgress(.42f))
        assertEquals(1f, gamingGameProgress(1f))
    }
}
