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
        add(gamingVersionFact("Choose version automatically", onActivate = choose?.let { { it("") } }))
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
        ))
    }
}

fun gamingVersionFact(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    onActivate: (() -> Unit)? = null,
) = GamingPageFact<Nothing>(title, value, subtitle, onActivate, tab = PageTab.VERSIONS, plainRow = true)
