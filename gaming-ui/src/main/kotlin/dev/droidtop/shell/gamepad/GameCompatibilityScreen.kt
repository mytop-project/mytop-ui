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
        existingChoiceMenu = "How it runs",
        initialTitleEvidence = when {
            canCheckTitle && !lookupEnabled -> GamingTitleCompatibility("Online game information is turned off in Settings.")
            entry.kind == LibraryEntryKind.CONSOLE_ROM && !canCheckTitle -> GamingTitleCompatibility("No supported public compatibility list is available for this console system.")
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
                CompatResult.Off -> GamingTitleCompatibility("Online game information is turned off in Settings.", status = "Turned off")
                CompatResult.Unsupported -> GamingTitleCompatibility("No supported compatibility list is available for this game.", status = "Unavailable")
                is CompatResult.NotListed -> GamingTitleCompatibility("${result.emulator}’s list does not identify this game.", status = "Not listed")
                is CompatResult.Failed -> GamingTitleCompatibility("The compatibility list could not be read. Try again later.", status = "Check failed")
                is CompatResult.Found -> GamingTitleCompatibility("${result.info.emulator}: ${result.info.rating}. Tested on other hardware; not a guarantee for your device.", result.info.listUrl)
            }
        }) else null,
    )
}
