package dev.droidtop.ui.shared

import dev.droidtop.library.settings.Notice
import dev.droidtop.library.settings.NoticeTone

/**
 * The one offline notice every network page shows while the device has no network (mytop-project/tracker#594): the catalog
 * screens that need it ([dev.droidtop.library.settings.CatalogScreen.needsNetwork]), and the pages drawn on their own
 * (the theme browser). Get games says the same title in its own row.
 */
object Offline {
    const val TITLE = "You're offline"
    const val BODY = "This page needs a connection. What it shows may be out of date, and its actions wait until you're back online."

    fun notice(): Notice = Notice(NoticeTone.Caution, TITLE, body = BODY)
}
