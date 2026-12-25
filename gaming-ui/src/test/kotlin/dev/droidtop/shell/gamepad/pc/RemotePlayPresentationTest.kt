package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.settings.WordsForTests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RemotePlayPresentationTest {
    @Before fun installWords() = WordsForTests.install()

    @Test fun `last reported capability does not imply current reachability`() {
        // The actual peer contract offers only the last hello, not an online
        // flag. It may be offline at the time of this deliberate attempt.
        val observed = computerPlayState("Test computer", supported = true, running = false)
        assertEquals(RemotePlayObservation.SUPPORTED, observed.remoteObservation)
        assertTrue(observed.pressable)
        assertTrue(observed.canLaunch)
        assertTrue(observed.detail.contains("Availability is checked"))
        val status = checkNotNull(observed.remoteObservation).status()
        assertEquals(PageStatusTone.PLAIN, status.tone)
        assertEquals("Remote play supported at last check", status.label)
    }

    @Test fun `unknown capability allows intentional attempt without a ready state`() {
        val unknown = computerPlayState("Test computer", supported = null, running = false)
        assertEquals(RemotePlayObservation.UNKNOWN, unknown.remoteObservation)
        assertEquals("Try streaming", unknown.verb)
        assertTrue(unknown.pressable)
        assertTrue(unknown.canLaunch)
        assertFalse(unknown.ready)
        val entry = LibraryEntry("computer:synthetic:game", "Synthetic game", LibraryEntryKind.COMPUTER_GAME)
        val statuses = pageStatuses(entry, unknown, null, null, null, null, false)
        assertEquals("Remote play not confirmed", statuses.first().label)
    }

    @Test fun `reported unsupported blocks starting but a running stream still resumes`() {
        val unavailable = computerPlayState("Test computer", supported = false, running = false)
        assertEquals(RemotePlayObservation.UNSUPPORTED, unavailable.remoteObservation)
        assertFalse(unavailable.pressable)
        assertFalse(unavailable.canLaunch)
        assertFalse(unavailable.ready)
        listOf(true, false, null).forEach { lastReported ->
            val running = computerPlayState("Test computer", supported = lastReported, running = true)
            assertEquals(RemotePlayObservation.RUNNING, running.remoteObservation)
            assertEquals("Resume", running.verb)
            assertTrue(running.canLaunch)
            assertTrue(running.ready)
        }
    }
}
