package dev.droidtop.shell.gamepad.query

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingFacetSelectionTest {
    @Test
    fun anInactiveFacetDoesNotReadEntryMetadata() {
        assertTrue(emptySet<String>().matchesGamingFacet { error("Inactive facet must not read metadata") })
    }

    @Test
    fun eitherSelectedValueMatchesButMissingMetadataDoesNot() {
        val selected = setOf("steam", "gog")
        assertTrue(selected.matchesGamingFacet { listOf("gog", "itch") })
        assertFalse(selected.matchesGamingFacet { listOf("itch") })
        assertFalse(selected.matchesGamingFacet { emptyList() })
    }
}
