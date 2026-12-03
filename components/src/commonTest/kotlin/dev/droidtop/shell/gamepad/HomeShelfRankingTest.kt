package dev.droidtop.shell.gamepad.pc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HomeShelfRankingTest {
    private data class Game(
        val title: String,
        val played: Long? = null,
        val added: Long? = null,
        val count: Long = 0,
    )

    @Test
    fun randomHomeGamePicksOnlyOneEligibleEntryPerIdentity() {
        val excluded = Game("Excluded", added = 1)
        val first = Game("Same game", added = 2)
        val duplicate = Game("Same game", added = 3)
        val other = Game("Another game", added = 4)
        val entries = listOf(excluded, first, duplicate, other)

        val picked = (0 until 100).map { seed ->
            randomHomeGame(entries, Game::title, eligible = { it != excluded }, random = kotlin.random.Random(seed))
        }.toSet()

        assertEquals(setOf<Game?>(first, other), picked)
        assertNull(randomHomeGame(entries, Game::title, eligible = { false }))
        assertNull(randomHomeGame(emptyList(), Game::title))
    }

    private fun recent(listed: List<Game>, active: List<Game>) =
        rankRecentGames(listed, active, 100, Game::title, Game::played, Game::added)

    @Test
    fun rememberedCardFollowsItsIdentityAndClampsAfterRemoval() {
        val remembered = ShelfItemFocus("b", 2)
        assertEquals(0, remembered.resolve(listOf("b", "a", "c")) { it })
        assertEquals(1, remembered.resolve(listOf("a", "c")) { it })
        assertEquals(0, remembered.resolve(emptyList<String>()) { it })
    }

    @Test
    fun shelfFactoriesKeepTheTotalAndOmitAnUnqualifiedShelf() {
        val games = (1..SHELF_LIMIT + 3).toList()
        val recentShelf = assertNotNull(recentGamesShelf(games))
        val mostPlayed = assertNotNull(mostPlayedHomeShelf(games))
        for (shelf in listOf(recentShelf, mostPlayed)) {
            assertEquals(games.size, shelf.total)
            assertEquals(games.take(SHELF_LIMIT), shelf.games)
        }
        assertNull(recentGamesShelf(emptyList<Int>()))
        assertNull(mostPlayedHomeShelf(listOf(1)))
    }

    @Test
    fun validPlayHistoryTakesPriorityOverAddedGames() {
        val older = Game("Older", played = 10)
        val newer = Game("Newer", played = 20)
        val future = Game("Future", played = 101)
        assertEquals(
            listOf(newer, older),
            recent(listOf(Game("New install", added = 99)), listOf(older, newer, future)),
        )
    }

    @Test
    fun noPlayHistoryFallsBackToRecentAdds() {
        val older = Game("Older", added = 1)
        val newer = Game("Newer", added = 2)
        assertEquals(listOf(newer, older), recent(listOf(older, Game("Unknown"), newer), emptyList()))
    }

    @Test
    fun mostPlayedUsesCountThenRecencyThenTitle() {
        val first = Game("High count", count = 3)
        val second = Game("Recent", played = 20, count = 2)
        val third = Game("Alpha", played = 10, count = 2)
        val fourth = Game("Zulu", played = 10, count = 2)
        assertEquals(
            listOf(first, second, third, fourth),
            rankMostPlayed(
                listOf(fourth, second, third, first, Game("Only once", count = 1)),
                Game::title, Game::played, Game::count,
            ),
        )
    }

    @Test
    fun restoresGameOnNewShelfBeforeFallingBackToPreviousPosition() {
        val shelves = listOf("recent" to listOf("other"), "favourites" to listOf("older", "target"))
        fun focus(game: String) = shelfFocusAfter(
            shelves, "recent", game, fallbackShelf = 0, fallbackItem = 2,
            shelfId = { it.first }, entries = { it.second }, gameId = { it },
        )
        assertEquals(1 to 1, focus("target"))
        assertEquals(0 to 0, focus("removed"))
    }
}
