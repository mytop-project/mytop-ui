package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeViewTransition
import kotlin.test.assertEquals
import kotlin.test.Test

/** [esDeTransitionKind]: the system view is the null group, every other view is a gamelist. */
class EsDeTransitionKindTest {
    @Test
    fun movingBetweenSystemViewsKeepsTheSystemTransition() {
        assertEquals(EsDeViewTransition.SYSTEM_TO_SYSTEM, esDeTransitionKind(null, null))
    }

    @Test
    fun enteringAGroupUsesSystemToGamelist() {
        assertEquals(EsDeViewTransition.SYSTEM_TO_GAMELIST, esDeTransitionKind(null, "snes"))
    }

    @Test
    fun returningToSystemsUsesGamelistToSystem() {
        assertEquals(EsDeViewTransition.GAMELIST_TO_SYSTEM, esDeTransitionKind("snes", null))
    }

    @Test
    fun movingBetweenGroupsUsesGamelistToGamelist() {
        assertEquals(EsDeViewTransition.GAMELIST_TO_GAMELIST, esDeTransitionKind("snes", "nes"))
    }
}
