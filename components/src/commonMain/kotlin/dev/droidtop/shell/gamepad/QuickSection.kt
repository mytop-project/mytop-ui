package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.QuickMenuSection

typealias QuickSection = QuickMenuSection

val QuickSection.glyph: QuickGlyph
    get() = when (this) {
        QuickSection.APPS -> QuickGlyph.APPS
        QuickSection.NOTIFICATIONS -> QuickGlyph.BELL
        QuickSection.SOCIAL -> QuickGlyph.PEOPLE
        QuickSection.CONNECTIONS -> QuickGlyph.NETWORK
        QuickSection.SYSTEM -> QuickGlyph.POWER
        QuickSection.PERFORMANCE -> QuickGlyph.GAUGE
        QuickSection.AUDIO -> QuickGlyph.VOLUME
        QuickSection.DISPLAY -> QuickGlyph.DISPLAY
        QuickSection.DOWNLOADS -> QuickGlyph.DOWNLOAD
        QuickSection.PLUGINS -> QuickGlyph.PLUGIN
        QuickSection.PROFILE -> QuickGlyph.PROFILE
    }
