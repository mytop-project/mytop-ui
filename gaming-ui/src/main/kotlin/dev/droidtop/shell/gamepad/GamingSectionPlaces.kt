package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.Place

internal val GamingSection.place: Place?
    get() = when (this) {
        GamingSection.STORES -> Place.STORES
        GamingSection.SOCIAL -> Place.SOCIAL
        GamingSection.DOWNLOADS -> Place.DOWNLOADS
        GamingSection.UPDATES -> Place.UPDATES
        GamingSection.PLUGINS -> Place.PLUGINS
        GamingSection.HOME, GamingSection.GAMES, GamingSection.PC_GAMES,
        GamingSection.APPS, GamingSection.SETTINGS, GamingSection.NEW_GAMES -> null
    }

internal val GamingSection.placeScreenId: String? get() = place?.screenId
