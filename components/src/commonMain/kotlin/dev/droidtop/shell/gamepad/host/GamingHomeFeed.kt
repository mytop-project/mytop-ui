package dev.droidtop.shell.gamepad.host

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

    /** A card was opened; [tab] is "news", "downloads" or "friends". */
    fun open(tab: String, cardId: String) {}
}
