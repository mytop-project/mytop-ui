package dev.droidtop.shell.gamepad.theme

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

/** The interface-sound roles, where each comes from, and the 50 ms throttle (docs/SPEC.md "Interface sounds"). */
class UiSoundsTest {

    private val theme = ES_DE_NAVIGATION_SOUND_NAMES.toSet()
    private val pack = UiSound.entries.map { it.packFile }.toSet()

    @Test
    fun themeSoundsOverrideBundledRoles() {
        assertEquals(UiSoundSource.Theme("scroll"), uiSoundSource(UiSound.MOVE, theme, pack))
        assertEquals(UiSoundSource.Theme("back"), uiSoundSource(UiSound.PANEL_CLOSE, theme, pack))
        // ES-DE has no bump or modal sound: the bundled set's.
        assertEquals(UiSoundSource.Pack("bump"), uiSoundSource(UiSound.BUMP, theme, pack))
        assertEquals(UiSoundSource.Pack("modal_show"), uiSoundSource(UiSound.MODAL_SHOW, theme, pack))
        // A theme that declares only some sounds: the rest come from the bundled set.
        assertEquals(UiSoundSource.Pack("launch"), uiSoundSource(UiSound.LAUNCH, setOf("scroll"), pack))
    }

    @Test
    fun aMissingCuePlaysNothing() {
        assertEquals(UiSoundSource.None, uiSoundSource(UiSound.TOAST, theme, emptySet()))
        assertEquals(UiSoundSource.None, uiSoundSource(UiSound.MOVE, emptySet(), emptySet()))
    }

    @Test
    fun eachRoleUsesAKnownThemeNameAndUniquePackFile() {
        UiSound.entries.forEach { sound -> sound.themeName?.let { assertTrue(it in ES_DE_NAVIGATION_SOUND_NAMES) } }
        assertEquals(UiSound.entries.size, pack.size)
    }

    @Test
    fun cuesAreThrottledExceptLaunch() {
        val throttle = CueThrottle()
        assertTrue(throttle.allow(UiSound.MOVE, 1_000))
        assertFalse(throttle.allow(UiSound.MOVE, 1_030))
        assertFalse(throttle.allow(UiSound.CONFIRM, 1_049))
        assertTrue(throttle.allow(UiSound.MOVE, 1_060))
        assertTrue(throttle.allow(UiSound.LAUNCH, 1_061))
    }

    @Test
    fun onlyDirectionCuesAreSuppressedForTouch() {
        assertTrue(UiSound.MOVE.move && UiSound.BUMP.move && UiSound.SLIDER.move && UiSound.TAB.move)
        assertFalse(UiSound.CONFIRM.move || UiSound.PANEL_OPEN.move || UiSound.MODAL_SHOW.move || UiSound.TOAST.move)
    }
}
