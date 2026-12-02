package dev.droidtop.shell.gamepad.pc

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeShelfRankingTest {
    private data class Game(
        val title: String,
        val played: Long? = null,
        val added: Long? = null,
        val count: Long = 0,
    )

    private fun recent(listed: List<Game>, active: List<Game>) =
        rankRecentGames(listed, active, 100, Game::title, Game::played, Game::added)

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
