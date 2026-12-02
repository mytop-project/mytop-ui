package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.GamingPageFact
import dev.droidtop.shell.gamepad.pc.PageTab
import kotlin.test.Test
import kotlin.test.assertEquals

class GamingDetailTextTest {
    @Test
    fun detailsKeepShortPathsAndAvoidRepeatingTheSameLink() {
        val path = GamingPageFact<Nothing>("Folder", value = "/games/doom", path = true, tab = PageTab.THREAD)
        assertEquals("/games/doom", path.detailText())

        val link = "https://example.test/store/games/game-with-a-very-long-slug"
        val source = GamingPageFact<Nothing>(link, tip = link, tab = PageTab.THREAD)
        assertEquals(link, source.detailText())
    }
}
