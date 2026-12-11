package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeGameShelvesTest {
    private fun game(id: String, lastPlayed: Long? = null, plays: Int = 0, added: Long = 0, hidden: Boolean = false) =
        LibraryEntry(
            id = id, title = id, kind = LibraryEntryKind.WINE_PROFILE, lastPlayedEpochMs = lastPlayed,
            playCount = plays, firstSeenEpochMs = added, hidden = hidden,
        )

    @Test
    fun playedGamesLeadAndMostPlayedNeedsTwo() {
        val shelves = gamingHomeShelves(
            listOf(game("old", lastPlayed = 10, plays = 5), game("new", lastPlayed = 20, plays = 3), game("never", added = 30)),
            emptyList(),
            now = 100,
        )
        assertEquals(listOf("Recent games", "Most played"), shelves.map { it.title })
        assertEquals(listOf("new", "old"), shelves[0].games.map { it.id })
        assertEquals(listOf("old", "new"), shelves[1].games.map { it.id })
    }

    @Test
    fun withNothingPlayedTheNewestAdditionsShowAndHiddenGamesNever() {
        val shelves = gamingHomeShelves(
            listOf(game("a", added = 1), game("b", added = 2), game("secret", added = 3, hidden = true)),
            emptyList(),
            now = 100,
        )
        assertEquals(listOf("b", "a"), shelves.single().games.map { it.id })
    }
}
