package dev.droidtop.library.settings

/** Quick Menu destinations in default rail order. Hosts supply the sections they support. */
enum class QuickMenuSection(val label: String) {
    APPS("Running apps"),
    NOTIFICATIONS("Notifications"),
    SOCIAL("Social"),
    CONNECTIONS("Connections"),
    SYSTEM("Power and mode"),
    PERFORMANCE("Performance"),
    AUDIO("Audio"),
    DISPLAY("Display"),
    DOWNLOADS("Downloads"),
    PLUGINS("Plugins"),
    PROFILE("Profile"),
}
