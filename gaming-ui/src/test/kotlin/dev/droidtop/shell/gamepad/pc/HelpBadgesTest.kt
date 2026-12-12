package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.settings.HelpBadges
import org.junit.Assert.assertEquals
import org.junit.Test

/** Help's page on badges says what every kind word on a game's picture means, and no word that no picture shows. */
class HelpBadgesTest {
    @Test
    fun helpNamesEveryBadgeKind() {
        assertEquals(BadgeKind.entries.map { it.word }, HelpBadges.CAPSULE_KINDS.map { it.first })
    }
}
