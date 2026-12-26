package dev.droidtop.shell.gamepad.pc

import kotlin.test.Test
import kotlin.test.assertEquals

class GamingLibraryFactsTest {
    @Test fun missingIsNotTreatedAsInstallOrUpdate() {
        assertEquals("Files missing · Favourite", gamingLibraryFacts(true, true, true, true))
    }

    @Test fun uninstalledStoreGameDoesNotPromiseUpdate() {
        assertEquals("Not installed", gamingLibraryFacts(false, false, true, false))
    }

    @Test fun noStoreStateDoesNotInventInstalled() {
        assertEquals("", gamingLibraryFacts(false, null, false, false))
        assertEquals("Favourite", gamingLibraryFacts(false, null, false, true))
    }

    @Test fun knownStateIsDisplayed() {
        assertEquals("Installed", gamingLibraryFacts(false, true, false, false))
        assertEquals("Update available", gamingLibraryFacts(false, true, true, false))
        assertEquals("Update available", gamingLibraryFacts(false, null, true, false))
    }
}
