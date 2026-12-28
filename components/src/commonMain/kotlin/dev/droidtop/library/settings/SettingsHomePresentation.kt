package dev.droidtop.library.settings

/** The primary Settings rail, common to all shells. Only categories the host supplied are ever drawn. */
object SettingsHomePresentation {
    val categoryOrder = listOf("Modes", "Library", "Accounts & Credentials", "Accounts", "Permissions", "Appearance", "Controls", "Displays", "Network", "System")

    fun section(label: String): String = when (label) {
        "Modes", "Library", "Accounts", "Accounts & Credentials" -> "Games & accounts"
        "Permissions" -> "Privacy & access"
        "Appearance", "Controls", "Displays" -> "Experience"
        "Network", "System" -> "Device"
        else -> "More settings"
    }

    /** Section labels occupy the associated category's row, not a separate focus stop or fake category. */
    fun sectionAbove(labels: List<String>, index: Int): String? {
        val current = labels.getOrNull(index)?.let(::section) ?: return null
        return current.takeIf { index == 0 || section(labels[index - 1]) != current }
    }

    /** Parent context only; the current page has its own title. Never repeat adjacent identical names. */
    fun breadcrumb(root: String, category: String?, parents: List<String>, current: String): String? {
        val unique = buildList {
            for (name in listOfNotNull(root, category) + parents) {
                if (name.isNotBlank() && lastOrNull() != name) add(name)
            }
        }.dropLastWhile { it == current }
        return unique.joinToString(" › ").ifBlank { null }
    }
}
