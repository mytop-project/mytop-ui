package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.gamingFactRowKeys
import dev.droidtop.shell.gamepad.pc.gamingOverviewFacts
import dev.droidtop.shell.gamepad.pc.gamingVersionPreferenceFacts
import kotlin.test.Test
import kotlin.test.assertEquals

class GameVersionRowKeysTest {
    @Test
    fun preferredVersionRetainsItsKeyWhenAutomaticChoiceAppears() {
        val versions = listOf("1.0", "2.0")
        val initial = gamingVersionPreferenceFacts(versions, "", null, null, null)
        val preferred = gamingVersionPreferenceFacts(versions, "2.0", null, null, null)
        val before = gamingFactRowKeys("versions", initial)
        val after = gamingFactRowKeys("versions", preferred)

        assertEquals(before, after.drop(1))
        assertEquals(after.size, after.toSet().size)
    }

    @Test
    fun overviewFactsRetainKeysWhenRunnerInformationArrives() {
        val initial = gamingOverviewFacts("A game description", installed = false)
        val refreshed = gamingOverviewFacts("An updated description", installed = false, platformsAndRunners = listOf("Steam"))

        assertEquals(gamingFactRowKeys("overview", initial), gamingFactRowKeys("overview", refreshed).drop(1))
    }
}
