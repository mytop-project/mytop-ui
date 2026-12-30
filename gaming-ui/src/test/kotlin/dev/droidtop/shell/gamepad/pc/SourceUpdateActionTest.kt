package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.Library
import dev.droidtop.library.ScopedReleaseOffer
import dev.droidtop.library.SourceKey
import dev.droidtop.library.settings.WordsForTests
import org.junit.Assert.*
import org.junit.Test
import org.junit.Before

class SourceUpdateActionTest {
    @Before fun installWords() = WordsForTests.install()

    private fun choice(id: String, provider: String, enabled: Boolean = true) = SourceUpdateChoice(
        ScopedReleaseOffer(id, "part:$id", "Part $id", "1.0", "2.0", SourceKey(provider, "record-$id")),
        provider, enabled, "Folder $id",
    )

    @Test fun singleAndMultipleProviderChoicesReuseExistingRecordFacet() {
        val library = Library(emptyList())
        val first = choice("1", "Forum")
        val second = choice("2", "Feed")
        assertEquals(SourceRecordScreen.ID, sourceUpdateScreen(library, "Game", listOf(first))?.id)
        assertEquals("choose_update_source", sourceUpdateScreen(library, "Game", listOf(first, second))?.id)
        assertNull(sourceUpdateScreen(library, "Game", listOf(choice("3", "Disabled", false))))
    }

    @Test fun exactPartActionAndUnavailableSource() {
        val first = choice("1", "Forum")
        val second = choice("2", "Forum")
        val disabled = choice("3", "Disabled", false)
        var opened: SourceUpdateChoice? = null
        val rows = sourceUpdateFacts(listOf(first, second, disabled)) { opened = it }
        assertEquals(3, rows.map { it.stableId }.distinct().size)
        rows[1].onActivate!!.invoke()
        assertEquals(second, opened)
        assertTrue(rows[1].subtitle!!.contains("Part 2"))
        assertNull(rows[2].onActivate)
    }
}
