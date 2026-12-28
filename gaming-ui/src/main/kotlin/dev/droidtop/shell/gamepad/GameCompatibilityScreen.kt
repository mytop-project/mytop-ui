package dev.droidtop.shell.gamepad

import android.content.Context
import dev.droidtop.library.CompatibilityAvailability
import dev.droidtop.library.GameNaming
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.gameinfo.CompatResult
import dev.droidtop.library.gameinfo.GameCompatibility
import dev.droidtop.library.gameinfo.GameInfoPrefs
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.words
import dev.droidtop.shell.gamepad.pc.RUN_WITH
import kotlinx.coroutines.CancellationException

/** Android fills the common menu from the actual game's local player/runner inventory. */
internal fun gameCompatibilityScreen(context: Context, entry: LibraryEntry): CatalogScreen {
    val app = context.applicationContext
    val canCheckTitle = entry.kind == LibraryEntryKind.CONSOLE_ROM && entry.systemId in setOf("psx", "n3ds")
    val lookupEnabled = canCheckTitle && GameInfoPrefs.lookupsOn(app)
    return gamingCompatibilityMenu(
        gameName = GameNaming.displayName(entry.title),
        load = {
            GameCompatibility.load(app, entry).rows.map { row ->
                GamingCompatibilityChoice(
                    id = row.id, name = row.label,
                    availability = when (row.availability) {
                        CompatibilityAvailability.INSTALLED -> GamingCompatibilityAvailability.INSTALLED
                        CompatibilityAvailability.CATALOGUED_NOT_INSTALLED -> GamingCompatibilityAvailability.CATALOGUED_NOT_INSTALLED
                        CompatibilityAvailability.READY -> GamingCompatibilityAvailability.READY
                        CompatibilityAvailability.NEEDS_SETUP -> GamingCompatibilityAvailability.NEEDS_SETUP
                        CompatibilityAvailability.NOT_ON_DEVICE -> GamingCompatibilityAvailability.NOT_ON_DEVICE
                        CompatibilityAvailability.NOT_FOR_GAME -> GamingCompatibilityAvailability.NOT_FOR_GAME
                    },
                    selected = row.selected, reason = row.reason,
                    platformEvidence = row.recommendation?.let { GamingCompatibilityEvidence(it.reason, it.source) },
                    recommendedByRuntime = row.recommendedByRuntime,
                )
            }
        },
        existingChoiceMenu = RUN_WITH,
        words = androidCompatibilityWords(),
        initialTitleEvidence = when {
            canCheckTitle && !lookupEnabled -> GamingTitleCompatibility(words(R.string.compatibility_lookup_off))
            entry.kind == LibraryEntryKind.CONSOLE_ROM && !canCheckTitle -> GamingTitleCompatibility(words(R.string.compatibility_no_list_console))
            else -> null
        },
        lookupTitle = if (lookupEnabled) ({
            val result = try {
                GameCompatibility.titleEvidence(app, entry)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CompatResult.Failed("Could not read compatibility information")
            }
            when (result) {
                CompatResult.Off -> GamingTitleCompatibility(words(R.string.compatibility_lookup_off), status = words(R.string.compatibility_status_off))
                CompatResult.Unsupported -> GamingTitleCompatibility(words(R.string.compatibility_no_list_game), status = words(R.string.compatibility_status_unavailable))
                is CompatResult.NotListed -> GamingTitleCompatibility(words(R.string.compatibility_not_listed, result.emulator), status = words(R.string.compatibility_status_not_listed))
                is CompatResult.Failed -> GamingTitleCompatibility(words(R.string.compatibility_lookup_failed), status = words(R.string.compatibility_status_failed))
                is CompatResult.Found -> GamingTitleCompatibility(words(R.string.compatibility_found, result.info.emulator, result.info.rating), result.info.listUrl, words(R.string.compatibility_status_found))
            }
        }) else null,
    )
}

private fun androidCompatibilityWords() = GamingCompatibilityWords(
    menuTitle = words(R.string.compatibility_title),
    players = words(R.string.compatibility_players),
    thisDevice = words(R.string.compatibility_this_device),
    availability = words(R.string.compatibility_availability),
    currentChoice = words(R.string.compatibility_current_choice),
    selected = words(R.string.compatibility_selected),
    defaultRuntime = words(R.string.compatibility_default_runtime),
    defaultRuntimeDetail = words(R.string.compatibility_default_runtime_detail),
    platformRecommendation = words(R.string.compatibility_platform_recommendation),
    sourceLabel = words(R.string.compatibility_source),
    platformScope = words(R.string.compatibility_platform_scope),
    empty = words(R.string.compatibility_empty),
    choiceHint = { words(R.string.compatibility_choice_hint, it) },
    thisGame = words(R.string.compatibility_this_game),
    checkTitle = words(R.string.compatibility_check),
    checkDescription = words(R.string.compatibility_check_description),
    availabilityLabel = { state -> words(when (state) {
        GamingCompatibilityAvailability.INSTALLED -> R.string.compatibility_installed
        GamingCompatibilityAvailability.CATALOGUED_NOT_INSTALLED -> R.string.compatibility_not_installed
        GamingCompatibilityAvailability.READY -> R.string.compatibility_ready
        GamingCompatibilityAvailability.NEEDS_SETUP -> R.string.compatibility_needs_setup
        GamingCompatibilityAvailability.NOT_ON_DEVICE -> R.string.compatibility_not_on_device
        GamingCompatibilityAvailability.NOT_FOR_GAME -> R.string.compatibility_not_for_game
    }) },
)
