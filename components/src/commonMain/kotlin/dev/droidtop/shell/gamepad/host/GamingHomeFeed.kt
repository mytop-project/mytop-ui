package dev.droidtop.shell.gamepad.host

import dev.droidtop.shell.gamepad.GamingSection
import dev.droidtop.shell.gamepad.pc.GamingHomeStripCard
import kotlinx.coroutines.flow.StateFlow

/**
 * What the host puts in Home's activity strip: what's new, what is downloading, and friends when the host has them.
 * A tab with nothing to show says so; the Downloads tab is there only while something downloads.
 */
interface GamingHomeFeed {
    val news: StateFlow<List<GamingHomeStripCard>>
    val downloads: StateFlow<List<GamingHomeStripCard>>
    val friends: StateFlow<List<GamingHomeStripCard>>? get() = null

    /**
     * Where opening a card goes, when it stands for a game or a section the shell itself draws: the shell then opens
     * that game's page or that section, and [open] is not called. Null leaves the card to [open].
     * [tab] is "news", "downloads" or "friends".
     */
    fun target(tab: String, cardId: String): GamingHomeCardTarget? = null

    /** A card was opened that [target] did not answer; [tab] is "news", "downloads" or "friends". */
    fun open(tab: String, cardId: String) {}
}

/** Where a Home strip card leads ([GamingHomeFeed.target]). */
sealed interface GamingHomeCardTarget {
    /** The page of the game with this library id. */
    data class Game(val id: String) : GamingHomeCardTarget

    /** One of the sections the host offers. */
    data class Section(val section: GamingSection) : GamingHomeCardTarget
}
