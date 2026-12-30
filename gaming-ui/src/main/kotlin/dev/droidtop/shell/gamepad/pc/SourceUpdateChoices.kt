package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.GameUpdates
import dev.droidtop.library.ScopedReleaseOffer
import dev.droidtop.library.SourceKey

/** A visible choice retains the exact installed copy and provider record selected by the shared library projection. */
internal data class SourceUpdateChoice(
    val offer: ScopedReleaseOffer<SourceKey>,
    val providerLabel: String,
    val sourceAvailable: Boolean,
    val targetLabel: String?,
) {
    val id: String get() = listOf(offer.targetEntryId, offer.sourceKey.source, offer.sourceKey.externalId)
        .joinToString("|") { "${it.length}:$it" }

    val description: String get() = listOfNotNull(
        offer.segmentLabel,
        targetLabel,
        GameUpdates.installedLabel(offer.installedVersion),
        if (!sourceAvailable) "Source unavailable" else null,
    ).joinToString(" · ")
}

internal fun sourceUpdateChoices(
    offers: List<ScopedReleaseOffer<SourceKey>>,
    providerLabels: Map<String, String>,
    targetLabels: Map<String, String>,
): List<SourceUpdateChoice> = offers.map { offer ->
    SourceUpdateChoice(
        offer,
        providerLabels[offer.sourceKey.source] ?: offer.sourceKey.source,
        offer.sourceKey.source in providerLabels,
        targetLabels[offer.targetEntryId],
    )
}.sortedWith(compareBy<SourceUpdateChoice> { it.offer.segmentLabel.orEmpty() }
    .thenBy { it.providerLabel }.thenBy { it.id })

/** The existing scalar badge may have several real providers. Do not select one implicitly. */
internal fun choicesForUpdate(choices: List<SourceUpdateChoice>, version: String?): List<SourceUpdateChoice> =
    version?.let { reported ->
        choices.filter { it.sourceAvailable && GameUpdates.sameReportedVersion(it.offer.offeredVersion, reported) }
    }.orEmpty()
