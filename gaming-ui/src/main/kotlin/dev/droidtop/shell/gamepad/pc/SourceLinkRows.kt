package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.settings.words
import dev.droidtop.shell.gamepad.R
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import dev.droidtop.shell.gamepad.CatalogNavigator
import dev.droidtop.shell.gamepad.FocusGlideHost
import dev.droidtop.shell.gamepad.ShellDialog
import dev.droidtop.shell.gamepad.input.GatePadInThisDialog
import dev.droidtop.shell.gamepad.input.HideSystemBarsInThisDialog
import dev.droidtop.library.LibraryGameGroup
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.ScopedReleaseOffer
import dev.droidtop.library.linkedSourceUpdates
import dev.droidtop.library.groupingPath
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.NestedScreenItem
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.droidtop.library.GameLinks
import dev.droidtop.library.GameUpdates
import dev.droidtop.library.Library
import dev.droidtop.library.SourceKey
import dev.droidtop.library.SourceLink
import dev.droidtop.library.UpdateSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * A game's links to its update sources (docs/SPEC.md 7g, "Where an update
 * comes from"; docs/plugin-api.md 3 A6): one row per `library.updates`
 * source on a folder game's page and in its options menu, the sheet that
 * links one (the source's own matches for the game's name, a person's
 * pasted link, or unlink, each confirmed with a second press), and the one
 * short line a check answers with. The source is a plugin; everything here
 * is droidtop's own UI.
 */

/**
 * The page's row for a linked source's own page (mytop-project/tracker#397 slice
 * E): it opens the link in the browser and fetches nothing. The page shows
 * only the link's host; the whole link is the row's tip. It is the Show
 * thread tab's row (mytop-project/tracker#845) until that tab draws the thread's
 * first post.
 */
internal const val OPEN_SOURCE_ROW = "Open source page"

/** "f95zone.to" of a link, for a row's value; null when [url] is not a web link. */
internal fun linkHost(url: String?): String? =
    url?.let { runCatching { java.net.URI(it.trim()).host }.getOrNull() }?.removePrefix("www.")?.takeIf { it.isNotBlank() }

/** What the paste field says when a source gives no hint of its own. */
internal const val SOURCE_LINK_HELP = "A link or id; blank unlinks"

/**
 * The game's update sources as rows: under Versions one per source (A links or changes it), and under Show thread
 * (mytop-project/tracker#845), for each linked one whose page is known, "View thread" with the page's host
 * (mytop-project/tracker#859; the owner: "there's no "view thread" button"). [onOpen] opens that page in droidtop's web view
 * with the source's session. Pure, for the tests.
 */
internal fun sourceRows(
    sources: List<UpdateSources.Source>,
    links: GameLinks?,
    onEdit: (UpdateSources.Source) -> Unit,
    onOpen: (UpdateSources.Source, String) -> Unit,
    conflictingSources: Set<String> = emptySet(),
    ambiguousKeys: Set<SourceKey> = emptySet(),
): List<PageFact> = sources.flatMap { source ->
    val link = links?.link(source.key)
    listOfNotNull(
        PageFact(
            source.label,
            value = link?.let { "#${it.externalId}" } ?: if (source.key in conflictingSources) "Link this copy" else "Link",
            subtitle = when {
                link?.answer?.gone == true -> "Gone: private, moved or deleted"
                link?.key?.let { it in ambiguousKeys } == true -> "Review which copy this record belongs to"
                source.key in conflictingSources -> "Other copies have different records"
                else -> null
            },
            onActivate = { onEdit(source) },
            tip = link?.answer?.url,
            tab = PageTab.VERSIONS,
            stableId = "linked-source:${source.key}",
        ),
        link?.answer?.url?.let { url ->
            linkHost(url)?.let { host ->
                gamingSourceLinkFact(
                    VIEW_THREAD_ROW,
                    value = host,
                    subtitle = source.label.takeIf { sources.size > 1 },
                    onActivate = { onOpen(source, url) },
                    tip = url,
                ).copy(stableId = "linked-source-page:${source.key}:${link?.externalId.orEmpty()}")
            }
        },
    )
}

/** The current grouped game's exact links and offered records, read as one batch from the library. */
internal data class PageSourceOffers(
    val byEntry: Map<String, List<SourceLink>> = emptyMap(),
    val offers: List<ScopedReleaseOffer<SourceKey>> = emptyList(),
    val labels: Map<String, String> = emptyMap(),
    val ambiguousKeys: Set<SourceKey> = emptySet(),
)

internal suspend fun readPageSourceOffers(library: Library, group: LibraryGameGroup?, selected: LibraryEntry): PageSourceOffers {
    val entries = group?.entriesByPath ?: mapOf(selected.id to selected)
    val links = library.gameUpdateLinks(entries.keys)
    val result = group?.linkedSourceUpdates(links)
    return PageSourceOffers(
        links,
        result?.offers.orEmpty(),
        entries.mapValues { (_, entry) -> entry.groupingPath()?.let { File(it).name } ?: entry.title },
        result?.ambiguousKeys.orEmpty(),
    )
}

/** All exact source offers stay visible on Versions, rather than silently choosing or suppressing a provider. */
internal fun sourceUpdateFacts(
    choices: List<SourceUpdateChoice>,
    onOpen: (SourceUpdateChoice) -> Unit,
): List<PageFact> = choices.map { choice ->
    gamingVersionFact(
        title = if (GameUpdates.relation(choice.offer.offeredVersion, choice.offer.installedVersion) == GameUpdates.Relation.UNORDERED) {
            "Review release from ${choice.providerLabel}"
        } else "Update from ${choice.providerLabel}",
        value = choice.offer.offeredVersion,
        subtitle = choice.description,
        onActivate = if (choice.sourceAvailable) ({ onOpen(choice) }) else null,
        stableId = "source-update:${choice.id}",
    )
}

/** The same exact update facet used by Downloads & Updates, opened from this game. A tie is an explicit choice. */
internal fun sourceUpdateScreen(library: Library, title: String, choices: List<SourceUpdateChoice>): CatalogScreen? {
    val available = choices.filter { it.sourceAvailable }
    fun record(choice: SourceUpdateChoice) = SourceRecordScreen.forUpdate(
        { library }, choice.offer.targetEntryId, title, choice.offer.offeredVersion, choice.offer.sourceKey,
    )
    return when (available.size) {
        0 -> null
        1 -> record(available.single())
        else -> CatalogScreen(
            id = "choose_update_source",
            title = words(R.string.gamepad_discovery_choose_source),
            groups = { _ -> listOf(CatalogGroup("update_source_choices", null, available.map { choice ->
                NestedScreenItem(
                    id = "update-source:${choice.id}",
                    title = choice.providerLabel,
                    subtitle = listOf(choice.offer.offeredVersion, choice.description).joinToString(" · "),
                    inline = record(choice),
                )
            })) },
        )
    }
}

/** Use the shared catalog navigator, not a second provider-specific downloads implementation. */
@Composable
internal fun SourceUpdateSheet(screen: CatalogScreen, onClose: () -> Unit) {
    ShellDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        GatePadInThisDialog()
        HideSystemBarsInThisDialog()
        FocusGlideHost(Modifier.fillMaxSize()) {
            CatalogNavigator(root = screen, onExit = onClose)
        }
    }
}

/** The game page's row that opens a linked source's page (mytop-project/tracker#859). */
internal const val VIEW_THREAD_ROW = "View thread"

/**
 * What a source's row says in the options menu: whether the game is
 * linked, and what the source last answered, in the one wording for an
 * update ([GameUpdates.line]).
 */
internal fun sourceLine(link: SourceLink?, available: String?, versions: List<String>): String {
    link ?: return "Not linked. Link it to be told when a new version is out"
    val answer = link.answer
    val id = "#${link.externalId}"
    val newest = answer?.version
    return when {
        answer == null -> "$id - not checked yet"
        answer.gone -> "$id is gone: private, moved or deleted"
        available != null -> "${GameUpdates.line(available)} - $id"
        newest == null -> "$id gives no version"
        versions.none { it.isNotEmpty() } -> "The newest is $newest; this game's folders name no version to compare"
        else -> "Up to date: $newest is the newest - $id"
    }
}

/**
 * What a check found, in one short line: why it failed, "Up to date", or
 * "v1.2 is available" ([GameUpdates.line]). Pure, for the tests.
 */
internal fun checkOutcomeLine(failure: String?, link: SourceLink?, versions: List<String>): String {
    if (failure != null) return failure
    val answer = link?.answer
    if (answer?.gone == true) return "Gone: private, moved or deleted"
    GameUpdates.available(answer?.version, versions)?.let { return GameUpdates.line(it) }
    val newest = answer?.version ?: return "The source gives no version"
    return if (versions.none { it.isNotEmpty() }) "Newest is $newest" else "Up to date"
}

/** "Check now" for [key], then the one short line for what it found ([checkOutcomeLine]). */
internal suspend fun checkSourceAndSay(
    library: Library,
    gameIds: Collection<String>,
    key: SourceKey,
    versions: List<String>,
): String {
    val failure = library.checkSourceNow(key)
    val exact = library.gameUpdateLinks(gameIds).values.flatten().filter { it.key == key }.distinct()
    return checkOutcomeLine(failure, exact.singleOrNull(), versions)
}

/**
 * A person's pasted text for [source] (a link, an id, or blank to unlink)
 * applied to the game whose folders are [gameIds], with each step said
 * through [say]. The source reads the text ([Library.resolveSourceText]):
 * droidtop does not know what any one site's links look like.
 */
internal suspend fun linkSourceFromText(
    library: Library,
    gameIds: Collection<String>,
    source: UpdateSources.Source,
    text: String,
    say: (String?) -> Unit,
) {
    if (text.isBlank()) {
        say("Unlinking...")
        library.linkSource(gameIds, source.key, null)
        say("Unlinked from ${source.label}.")
        return
    }
    say("Looking it up...")
    val found = library.resolveSourceText(source.key, text.trim())
    if (found == null) {
        say("${source.label} does not know that link" + (source.hint?.let { ": $it" } ?: ""))
        return
    }
    linkFound(library, gameIds, source, found, say)
}

private suspend fun linkFound(
    library: Library,
    gameIds: Collection<String>,
    source: UpdateSources.Source,
    found: UpdateSources.Found,
    say: (String?) -> Unit,
) {
    val name = found.title ?: "#${found.externalId}"
    say("Linking $name...")
    val failure = library.linkSource(gameIds, source.key, found.externalId)
    say(if (failure != null) "Linked $name, but checking it failed: $failure" else "Linked $name.")
}

/**
 * The sheet that links the game to [source]: first the search, "Search for: <text>", which starts as [gameTitle] and
 * which the person changes in the shell's text entry (the touch keyboard or the pad's), then the source's own matches
 * for that text (best first), then "Type a link or id", then "Unlink" when it is linked. Every row asks twice
 * ([SameGamePicker]): linking changes what the library tells the person about the game. mytop-project/tracker#861: the
 * owner, "manual search for all sources, especially when matching, is a necessity. Right now, it forces you to use the
 * folder name."
 */
@Composable
internal fun SourceLinkSheet(
    library: Library,
    gameIds: Collection<String>,
    gameTitle: String,
    versions: List<String>,
    source: UpdateSources.Source,
    current: SourceLink?,
    /** The caller's scope, which outlives the sheet: a typed link is applied after the sheet closes. */
    scope: CoroutineScope,
    say: (String?) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember(source.key, gameTitle) { mutableStateOf(gameTitle) }
    val typedLink = current?.answer?.url ?: current?.externalId.orEmpty()
    val found by produceState<List<UpdateSources.Found>?>(null, source.key, query) {
        value = null
        value = library.sourceMatches(source.key, query, versions)
    }
    val matches = found.orEmpty()
    // The search first, then the matches, then the typed link and Unlink.
    val first = 1
    val typeIndex = first + matches.size
    val choices = buildList {
        // The search and the typed link are typed in their own rows (no editor, no panel: mytop-project/tracker#954 item 12).
        add(SameGameChoice(searchRowTitle(query), "Change what is searched for", TypedChoice(query, gameTitle, search = true)))
        matches.forEach { match ->
            add(
                SameGameChoice(
                    match.title ?: "#${match.externalId}",
                    listOfNotNull(match.version, match.note, "#${match.externalId}").joinToString(" · "),
                ),
            )
        }
        add(SameGameChoice("Type a link or id", source.hint ?: SOURCE_LINK_HELP, TypedChoice(typedLink, source.hint ?: SOURCE_LINK_HELP)))
        if (current != null) add(SameGameChoice("Unlink", "#${current.externalId}"))
    }
    SameGamePicker(
        focusLabel = source.label,
        question = when {
            found == null -> "Looking for $query on ${source.label}..."
            matches.isEmpty() -> "${source.label} found nothing named like $query"
            else -> "Which one is $gameTitle?"
        },
        choices = choices,
        confirmLine = { choice ->
            when (val index = choices.indexOf(choice)) {
                typeIndex + 1 -> "Press again: ${source.label} stops checking this game"
                else -> "Press again: link this game to ${matches[index - first].title ?: "#" + matches[index - first].externalId}"
            }
        },
        workingLine = "Linking...",
        onPick = { index ->
            var said: String? = null
            when (index) {
                typeIndex + 1 -> linkSourceFromText(library, gameIds, source, "") { said = it }
                else -> linkFound(library, gameIds, source, matches[index - first]) { said = it }
            }
            said.orEmpty()
        },
        onDone = { message ->
            say(message.ifEmpty { null })
            onClose()
        },
        onDismiss = onClose,
        onTyped = { index, text ->
            when (index) {
                0 -> query = searchText(text, gameTitle)
                // A typed link applies once the sheet closes. The field starts from the link in force, so a change is meant:
                // cleared, it unlinks, as every source's line says ("blank unlinks"); left as it was, nothing happens.
                typeIndex -> if (text.trim() != typedLink.trim()) {
                    onClose()
                    scope.launch { linkSourceFromText(library, gameIds, source, text, say) }
                }
            }
        },
    )
}

/** The search row's title: what is searched for now. Pure. */
internal fun searchRowTitle(query: String): String = "Search for: $query"

/** The text to search with: what the person typed, trimmed, or [suggestion] when they left it blank. Pure. */
internal fun searchText(typed: String, suggestion: String): String = typed.trim().ifEmpty { suggestion }
