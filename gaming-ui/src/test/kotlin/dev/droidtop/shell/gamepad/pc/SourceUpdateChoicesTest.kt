package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.GameUpdates
import dev.droidtop.library.ScopedInstalledCopy
import dev.droidtop.library.ScopedReleaseEvidence
import dev.droidtop.library.ScopedReleaseOffers
import dev.droidtop.library.SourceKey
import org.junit.Assert.*
import org.junit.Test

class SourceUpdateChoicesTest {
    private fun evidence(source: String, id: String, version: String) =
        ScopedReleaseEvidence(SourceKey(source, id), version, false)

    private fun copy(id: String, scope: String, part: String?, version: String, vararg evidence: ScopedReleaseEvidence<SourceKey>) =
        ScopedInstalledCopy(id, scope, part, version, true, evidence.toList())

    private fun choices(vararg copies: ScopedInstalledCopy<SourceKey>) = sourceUpdateChoices(
        ScopedReleaseOffers.project(copies.toList(), GameUpdates::sameReportedVersion, GameUpdates::available).offers,
        mapOf("forum" to "Forum", "feed" to "Feed"),
        copies.associate { it.entryId to "Folder ${it.entryId}" },
    )

    @Test fun `two providers that offer the same version remain two exact hero choices`() {
        val choices = choices(copy("game", "whole", null, "1.0",
            evidence("forum", "27", "2.0"), evidence("feed", "release-8", "v2.0")))
        assertEquals(setOf(SourceKey("forum", "27"), SourceKey("feed", "release-8")), choicesForUpdate(choices, "2.0").map { it.offer.sourceKey }.toSet())
        assertEquals(2, choices.map { it.id }.distinct().size)
        assertEquals(listOf("Feed", "Forum"), choices.map { it.providerLabel })
    }

    @Test fun `part variants keep their own record installed version and target folder`() {
        val choices = choices(
            copy("first", "part:1", "Part 1", "5.0", evidence("forum", "one", "6.0")),
            copy("second", "part:2", "Part 2", "1.0", evidence("forum", "two", "2.0")),
        )
        assertEquals(listOf("first", "second"), choices.map { it.offer.targetEntryId })
        assertEquals(listOf("5.0", "1.0"), choices.map { it.offer.installedVersion })
        assertEquals(listOf("one", "two"), choices.map { it.offer.sourceKey.externalId })
        assertTrue(choices[1].description.contains("Part 2"))
        assertTrue(choices[1].description.contains("Folder second"))
    }

    @Test fun `a shared record across different parts is not guessed and unavailable providers cannot update`() {
        val ambiguous = choices(
            copy("first", "part:1", "Part 1", "1.0", evidence("forum", "same", "2.0")),
            copy("second", "part:2", "Part 2", "1.0", evidence("forum", "same", "2.0")),
        )
        assertTrue(ambiguous.isEmpty())
        val unavailable = choices(copy("game", "whole", null, "1.0", evidence("disabled-provider", "one", "2.0")))
        assertFalse(unavailable.single().sourceAvailable)
        assertTrue(choicesForUpdate(unavailable, "2.0").isEmpty())
        assertTrue(unavailable.single().description.contains("Source unavailable"))
    }
}
