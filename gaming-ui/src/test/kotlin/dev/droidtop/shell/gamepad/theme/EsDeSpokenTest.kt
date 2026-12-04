package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.settings.WordsForTests
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** What TalkBack reads for a themed list's entry under the cursor (mytop-project/tracker#728). */
class EsDeSpokenTest {
    @Before
    fun installWords() = WordsForTests.install()

    private fun item(label: String, favorite: Boolean = false, system: String? = null) =
        EsDePrimaryEntry(key = label, label = label, logoPath = null, onSelect = {}, favorite = favorite, sourceSystemName = system)

    @Test
    fun `the name and the position`() {
        assertEquals("Doom, 2 of 3", describeEsDeEntry(item("Doom"), position = 2, count = 3))
    }

    @Test
    fun `a favourite says so, and a collection names the system`() {
        assertEquals("Doom, favourite, PC, 1 of 1", describeEsDeEntry(item("Doom", favorite = true, system = "PC"), position = 1, count = 1))
    }

    @Test
    fun `blank labels leave only the position`() {
        assertEquals("1 of 1", describeEsDeEntry(item(""), position = 1, count = 1))
    }
}
