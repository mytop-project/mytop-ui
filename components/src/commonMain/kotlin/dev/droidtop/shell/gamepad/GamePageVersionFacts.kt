package dev.droidtop.shell.gamepad.pc

/** Labels and actions for the version selected by a host's launcher. */
fun gamingVersionPreferenceFacts(
    versions: List<String>,
    preferred: String,
    local: Set<String>?,
    launchable: Set<String>?,
    choose: ((String) -> Unit)?,
): List<GamingPageFact<Nothing>> = buildList {
    if (preferred.isNotBlank()) {
        add(gamingVersionFact("Choose version automatically", onActivate = choose?.let { { it("") } }, stableId = "automatic"))
    }
    for (version in versions) {
        val selectable = version.isNotBlank() && (launchable == null || version in launchable)
        val isPreferred = version.isNotBlank() && version == preferred
        add(gamingVersionFact(
            title = version.ifBlank { "Version not recorded" },
            value = when {
                isPreferred && selectable -> "Preferred version"
                isPreferred -> "Saved preference unavailable"
                selectable -> "Prefer"
                else -> null
            },
            subtitle = "No local folder recorded".takeIf { local != null && version !in local },
            onActivate = choose?.takeIf { selectable && !isPreferred }?.let { { it(version) } },
            stableId = "version:$version",
        ))
    }
}

fun gamingVersionFact(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    onActivate: (() -> Unit)? = null,
    stableId: String? = null,
) = GamingPageFact<Nothing>(
    title, value, subtitle, onActivate, tab = PageTab.VERSIONS, plainRow = true, stableId = stableId,
)

/** An update reported by a library provider, with the provider action supplied by the host. */
fun gamingVersionUpdateFact(
    version: String?,
    source: String?,
    folder: String?,
    actionLabel: String?,
    onOpen: (() -> Unit)?,
): GamingPageFact<Nothing> = gamingVersionFact(
    title = version?.takeIf(String::isNotBlank)?.let { "Version $it" } ?: "A newer version was reported",
    value = actionLabel,
    subtitle = listOfNotNull(source?.let { "Reported by $it" }, folder).joinToString("\n").ifBlank { null },
    onActivate = onOpen,
    stableId = listOf(version, source, folder).joinToString("|") { part -> "${part.orEmpty().length}:${part.orEmpty()}" },
)
