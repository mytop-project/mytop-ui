package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.EngineRegistryParser
import dev.droidtop.library.GameEngine
import dev.droidtop.library.displayName
import org.junit.Assert.assertEquals
import org.junit.Test

class EnginePickerLabelsTest {
    @Test fun `RPG Maker choices have the exact registered variants rather than the family label`() {
        val expected = linkedMapOf(
            "rpgmaker-mv" to "RPG Maker MV",
            "rpgmaker-mz" to "RPG Maker MZ",
            "rpgmaker-vxace" to "RPG Maker VX Ace",
            "rpgmaker-vx" to "RPG Maker VX",
            "rpgmaker-xp" to "RPG Maker XP",
            "rpgmaker-2000-2003" to "RPG Maker 2000 / 2003",
        )
        val identities = EngineRegistryParser.ENGINE_IDS.filterKeys { it.startsWith("rpgmaker-") }
        assertEquals(expected.keys, identities.keys)
        assertEquals(expected, identities.mapValues { engineChoiceLabel(it.value) })
        assertEquals(6, identities.values.map(::engineChoiceLabel).toSet().size)
        assertEquals(setOf("RPG Maker"), identities.values.map { it.displayName() }.toSet())
    }

    @Test fun `other registered engines retain their established names`() {
        val other = GameEngine.entries.filterNot { it.name.startsWith("RPG_MAKER_") }
        assertEquals(other.map { it.displayName() }, other.map(::engineChoiceLabel))
    }
}
