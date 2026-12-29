package dev.droidtop.shell.gamepad.pc

fun <Entry> randomHomeGame(
    entries: List<Entry>,
    id: (Entry) -> String,
    eligible: (Entry) -> Boolean = { true },
    random: kotlin.random.Random = kotlin.random.Random.Default,
): Entry? = entries.filter(eligible).distinctBy(id).randomOrNull(random)

const val SHELF_LIMIT = 24
const val SHELF_RECENT_GAMES = "recent-games"
const val SHELF_MOST_PLAYED = "most-played"
internal const val SHELF_LIBRARY = "library"
const val MOST_PLAYED_MIN = 2

data class GamingHomeShelf<Entry>(val id: String, val title: String, val games: List<Entry>, val total: Int)

fun <Entry> recentGamesShelf(games: List<Entry>, title: String = "Recent games"): GamingHomeShelf<Entry>? =
    games.takeIf { it.isNotEmpty() }?.let { GamingHomeShelf(SHELF_RECENT_GAMES, title, it.take(SHELF_LIMIT), it.size) }

fun <Entry> mostPlayedHomeShelf(games: List<Entry>): GamingHomeShelf<Entry>? =
    games.takeIf { it.size >= 2 }?.let { GamingHomeShelf(SHELF_MOST_PLAYED, "Most played", it.take(SHELF_LIMIT), it.size) }

/**
 * The fallback shelf for a surface that has no ranked shelf: the [entries] a list shows, one per [id], by name
 * (ignoring case) then id, so the order does not depend on the order they arrive in. Null when there are none. It
 * invents nothing, and the surface only asks for it when it has no other shelf.
 */
internal fun <Entry> libraryFallbackShelf(
    entries: List<Entry>,
    id: (Entry) -> String,
    title: (Entry) -> String,
    shelfTitle: String = "Your library",
): GamingHomeShelf<Entry>? {
    val ordered = entries
        .sortedWith(compareBy<Entry> { title(it).lowercase() }.thenBy { id(it) }.thenBy { title(it) })
        .distinctBy(id)
    return ordered.takeIf { it.isNotEmpty() }
        ?.let { GamingHomeShelf(SHELF_LIBRARY, shelfTitle, it.take(SHELF_LIMIT), it.size) }
}

const val HOME_NEWS_DAY_MS = 24L * 60 * 60 * 1000
const val HOME_ADDED_WINDOW_DAYS = 14

data class HomeAdditionGroup<Place, Entry>(
    val place: Place,
    val day: Long,
    val newestAt: Long,
    val entries: List<Entry>,
)

/** Coalesces games added to the same place on the same day within the Home news window. */
fun <Place, Entry> recentHomeAdditions(
    entries: List<Entry>,
    now: Long,
    placeOf: (Entry) -> Place,
    addedAt: (Entry) -> Long?,
): List<HomeAdditionGroup<Place, Entry>> {
    val since = now - HOME_ADDED_WINDOW_DAYS * HOME_NEWS_DAY_MS
    return entries.mapNotNull { entry ->
        addedAt(entry)?.takeIf { it in (since + 1)..now }?.let { entry to it }
    }.groupBy { (entry, at) -> placeOf(entry) to at / HOME_NEWS_DAY_MS }
        .map { (key, games) ->
            HomeAdditionGroup(key.first, key.second, games.maxOf { it.second }, games.map { it.first })
        }
}

/** Home prefers games already played, then falls back to the most recently added games. */
fun <Entry> rankRecentGames(
    listed: List<Entry>,
    active: List<Entry>,
    now: Long,
    title: (Entry) -> String,
    lastPlayed: (Entry) -> Long?,
    addedAt: (Entry) -> Long?,
): List<Entry> {
    val played = active.mapNotNull { entry ->
        lastPlayed(entry)?.takeIf { it <= now }?.let { entry to it }
    }
    val recent = played.ifEmpty {
        listed.mapNotNull { entry -> addedAt(entry)?.takeIf { it > 0L }?.let { entry to it } }
    }
    return recent.sortedWith(compareByDescending<Pair<Entry, Long>> { it.second }
        .thenBy { title(it.first).lowercase() }).map { it.first }
}

fun <Entry> rankMostPlayed(
    games: List<Entry>,
    title: (Entry) -> String,
    lastPlayed: (Entry) -> Long?,
    playCount: (Entry) -> Long,
): List<Entry> =
    games.filter { playCount(it) >= MOST_PLAYED_MIN }
        .sortedWith(compareByDescending<Entry>(playCount)
            .thenByDescending { lastPlayed(it) ?: 0L }
            .thenBy { title(it).lowercase() })

/** Remembers a card by identity, using its old position if the game leaves the shelf. */
data class ShelfItemFocus(val gameId: String, val index: Int) {
    fun <Entry> resolve(entries: List<Entry>, id: (Entry) -> String): Int {
        val matching = entries.indexOfFirst { id(it) == gameId }
        return if (matching >= 0) matching else index.coerceIn(0, entries.lastIndex.coerceAtLeast(0))
    }
}

/** Finds the same game after a shelf refresh, or clamps the previous position. */
fun <Shelf, Entry> shelfFocusAfter(
    shelves: List<Shelf>,
    preferredShelfId: String?,
    preferredGameId: String?,
    fallbackShelf: Int,
    fallbackItem: Int,
    shelfId: (Shelf) -> String,
    entries: (Shelf) -> List<Entry>,
    gameId: (Entry) -> String,
): Pair<Int, Int> {
    if (shelves.isEmpty()) return 0 to 0
    val preferred = shelves.indexOfFirst { shelfId(it) == preferredShelfId }
    fun findGame(shelf: Shelf): Int =
        if (preferredGameId == null) -1 else entries(shelf).indexOfFirst { gameId(it) == preferredGameId }

    val preferredItem = shelves.getOrNull(preferred)?.let(::findGame) ?: -1
    if (preferredItem >= 0) return preferred to preferredItem
    shelves.forEachIndexed { index, shelf ->
        val item = findGame(shelf)
        if (item >= 0) return index to item
    }

    val shelf = if (preferred >= 0) preferred else fallbackShelf.coerceIn(shelves.indices)
    return shelf to fallbackItem.coerceIn(0, entries(shelves[shelf]).lastIndex.coerceAtLeast(0))
}
