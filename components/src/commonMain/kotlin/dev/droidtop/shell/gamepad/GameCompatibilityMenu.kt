package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.AsyncActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogItem
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.NestedScreenItem
import dev.droidtop.library.settings.TextBlockItem

/** Facts supplied by the host for this game and this device, never a prediction of playability. */
enum class GamingCompatibilityAvailability(val label: String) {
    INSTALLED("Installed"), CATALOGUED_NOT_INSTALLED("Not installed"), READY("Ready"),
    NEEDS_SETUP("Needs setup"), NOT_ON_DEVICE("Unavailable on this device"), NOT_FOR_GAME("Not for this game"),
}

data class GamingCompatibilityEvidence(val reason: String, val source: String)

data class GamingCompatibilityChoice(
    val id: String,
    val name: String,
    val availability: GamingCompatibilityAvailability,
    val selected: Boolean = false,
    val reason: String? = null,
    val platformEvidence: GamingCompatibilityEvidence? = null,
    val recommendedByRuntime: Boolean = false,
)

data class GamingTitleCompatibility(val summary: String, val source: String? = null, val status: String = "Result available")

/** Host language for the common catalog. Standalone hosts may use the English defaults. */
data class GamingCompatibilityWords(
    val menuTitle: String = "Compatibility",
    val players: String = "Players and runners",
    val thisDevice: String = "This device",
    val availability: String = "Availability",
    val currentChoice: String = "Current choice",
    val selected: String = "Selected",
    val defaultRuntime: String = "Default runtime",
    val defaultRuntimeDetail: String = "The launcher’s default runner for this game. This is not a game compatibility test.",
    val platformRecommendation: String = "Platform recommendation",
    val sourceLabel: String = "Source",
    val platformScope: String = "This recommendation is for the console system, not this individual game.",
    val empty: String = "Compatibility information isn’t available for this game.",
    val choiceHint: (String) -> String = { "To change how this game starts, use $it on its game page when available." },
    val thisGame: String = "This game",
    val checkTitle: String = "Check game compatibility",
    val checkDescription: String = "Look up this game in its emulator’s public list.",
    val availabilityLabel: (GamingCompatibilityAvailability) -> String = { it.label },
)

private fun compatibilityDetails(choice: GamingCompatibilityChoice, words: GamingCompatibilityWords): CatalogScreen = CatalogScreen(
    id = "compatibility.detail.${choice.id}", title = choice.name,
    groups = {
        listOf(CatalogGroup("device", words.thisDevice, listOfNotNull(
            ActionItem("availability", words.availability, value = words.availabilityLabel(choice.availability)),
            if (choice.selected) ActionItem("selected", words.currentChoice, value = words.selected) else null,
            choice.reason?.let { TextBlockItem("reason", it) },
            if (choice.recommendedByRuntime) TextBlockItem("runtime", words.defaultRuntimeDetail) else null,
        ))) + choice.platformEvidence?.let { evidence ->
            listOf(CatalogGroup("platform", words.platformRecommendation, listOf(
                TextBlockItem("recommendation", evidence.reason),
                TextBlockItem("source", evidence.source, title = words.sourceLabel),
                TextBlockItem("scope", words.platformScope),
            )))
        }.orEmpty()
    },
)

/** Shared catalog route: selection/install remain with the same existing Run with / How it runs controls. */
fun gamingCompatibilityMenu(
    gameName: String,
    load: suspend () -> List<GamingCompatibilityChoice>,
    existingChoiceMenu: String,
    initialTitleEvidence: GamingTitleCompatibility? = null,
    lookupTitle: (suspend () -> GamingTitleCompatibility)? = null,
    words: GamingCompatibilityWords = GamingCompatibilityWords(),
): CatalogScreen {
    var titleEvidence = initialTitleEvidence
    return CatalogScreen(id = "game.compatibility", title = words.menuTitle, subtitle = gameName, groups = {
        val choices = load().distinctBy { it.id }
        listOf(
            CatalogGroup("choices", words.players, choices.map<GamingCompatibilityChoice, CatalogItem> { choice ->
                NestedScreenItem(
                    id = "compatibility.choice.${choice.id}", title = choice.name,
                    subtitle = listOfNotNull(words.availabilityLabel(choice.availability), words.selected.takeIf { choice.selected },
                        words.platformRecommendation.takeIf { choice.platformEvidence != null },
                        words.defaultRuntime.takeIf { choice.recommendedByRuntime }).joinToString(" · "),
                    inline = compatibilityDetails(choice, words), summaryShown = true,
                )
            }.ifEmpty { listOf(TextBlockItem("empty", words.empty)) }, category = words.menuTitle),
            CatalogGroup("choose", null, listOf(TextBlockItem("choose.text", words.choiceHint(existingChoiceMenu))), category = words.menuTitle),
        ) + if (titleEvidence != null || lookupTitle != null) listOf(CatalogGroup("title", words.thisGame, listOfNotNull(
            titleEvidence?.let { evidence -> TextBlockItem("title.result", evidence.summary) },
            titleEvidence?.source?.let { source -> TextBlockItem("title.source", source, title = words.sourceLabel) },
            lookupTitle?.let { lookup -> AsyncActionItem("title.check", words.checkTitle, words.checkDescription, run = { _, _ ->
                val result = lookup()
                titleEvidence = result
                result.status
            }) },
        ), category = words.menuTitle)) else emptyList()
    })
}
