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

private fun compatibilityDetails(choice: GamingCompatibilityChoice): CatalogScreen = CatalogScreen(
    id = "compatibility.detail.${choice.id}", title = choice.name,
    groups = {
        listOf(CatalogGroup("device", "This device", listOfNotNull(
            ActionItem("availability", "Availability", value = choice.availability.label),
            if (choice.selected) ActionItem("selected", "Current choice", value = "Selected") else null,
            choice.reason?.let { TextBlockItem("reason", it) },
            if (choice.recommendedByRuntime) TextBlockItem("runtime", "The launcher’s default runner for this game. This is not a game compatibility test.") else null,
        ))) + choice.platformEvidence?.let { evidence ->
            listOf(CatalogGroup("platform", "Platform recommendation", listOf(
                TextBlockItem("recommendation", evidence.reason),
                TextBlockItem("source", evidence.source, title = "Source"),
                TextBlockItem("scope", "This recommendation is for the console system, not this individual game."),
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
): CatalogScreen {
    var titleEvidence = initialTitleEvidence
    return CatalogScreen(id = "game.compatibility", title = "Compatibility", subtitle = gameName, groups = {
        val choices = load().distinctBy { it.id }
        listOf(
            CatalogGroup("choices", "Players and runners", choices.map<GamingCompatibilityChoice, CatalogItem> { choice ->
                NestedScreenItem(
                    id = "compatibility.choice.${choice.id}", title = choice.name,
                    subtitle = listOfNotNull(choice.availability.label, "Selected".takeIf { choice.selected },
                        "Platform recommendation".takeIf { choice.platformEvidence != null },
                        "Default runtime".takeIf { choice.recommendedByRuntime }).joinToString(" · "),
                    inline = compatibilityDetails(choice), summaryShown = true,
                )
            }.ifEmpty { listOf(TextBlockItem("empty", "Compatibility information isn’t available for this game.")) }, category = "Compatibility"),
            CatalogGroup("choose", null, listOf(TextBlockItem("choose.text", "To change how this game starts, use $existingChoiceMenu on its game page when available.")), category = "Compatibility"),
        ) + if (titleEvidence != null || lookupTitle != null) listOf(CatalogGroup("title", "This game", listOfNotNull(
            titleEvidence?.let { evidence -> TextBlockItem("title.result", evidence.summary) },
            titleEvidence?.source?.let { source -> TextBlockItem("title.source", source, title = "Source") },
            lookupTitle?.let { lookup -> AsyncActionItem("title.check", "Check game compatibility", "Look up this game in its emulator’s public list.", run = { _, _ ->
                val result = lookup()
                titleEvidence = result
                result.status
            }) },
        ), category = "Compatibility")) else emptyList()
    })
}
