package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.PcInfo
import dev.droidtop.library.PcSource
import dev.droidtop.library.settings.WordsForTests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Before
import org.junit.After

/** A game only on one of the person's computers: its page streams it (docs/SPEC.md 7o). */
class PcComputerGameStateTest {
    @Before fun installWords() = WordsForTests.install()
    @After fun clearName() { PcSource.computerNames.remove("abc123") }

    private val steamOnPc = LibraryEntry(
        id = "computer:abc123:steam:400",
        title = "Portal",
        kind = LibraryEntryKind.COMPUTER_GAME,
        pcInfo = PcInfo(storeId = "steam:400", installed = false),
    )

    @Test
    fun `an unconfirmed computer game offers a deliberate connection attempt without a runner picker`() {
        PcSource.computerNames["abc123"] = "DESKTOP-PC"
        val state = playStateOf(null, steamOnPc)
        assertEquals("Try streaming", state.verb)
        assertEquals("Remote play on DESKTOP-PC is not confirmed yet. Try connecting.", state.detail)
        assertEquals(RemotePlayObservation.UNKNOWN, state.remoteObservation)
        assertTrue(state.pressable && state.canLaunch)
        assertFalse(state.ready)
        assertFalse(state.chooseEngine)
    }

    @Test
    fun `a store id does not make it this device's store row`() {
        assertFalse(steamOnPc.isStoreRow())
        assertNull(storeStageOf(steamOnPc, null))
    }
}
