package dev.droidtop.shell.gamepad.host

/**
 * What the shell's Settings draws: pages of rows, built by the host. Nothing here names a platform; a row changes
 * something by calling back, and the page is read again afterwards so it shows what is now true.
 */
class GamingSettingsPage(val title: String, val items: List<GamingSettingItem>)

sealed interface GamingSettingItem {
    val id: String
    val title: String
    val subtitle: String?
}

class GamingToggle(
    override val id: String,
    override val title: String,
    val on: Boolean,
    val onChange: suspend (Boolean) -> Unit,
    override val subtitle: String? = null,
) : GamingSettingItem

class GamingChoice(
    override val id: String,
    override val title: String,
    /** Value and label of each choice, in order. */
    val options: List<Pair<String, String>>,
    val current: String?,
    val onSelect: suspend (String) -> Unit,
    override val subtitle: String? = null,
) : GamingSettingItem

class GamingSlider(
    override val id: String,
    override val title: String,
    val min: Int,
    val max: Int,
    val current: Int,
    val onChange: suspend (Int) -> Unit,
    override val subtitle: String? = null,
) : GamingSettingItem

/** A row that does something. [confirm], when set, is asked first; the answer is what the row then says, or null. */
class GamingSettingAction(
    override val id: String,
    override val title: String,
    val run: suspend () -> String?,
    val value: String? = null,
    val confirm: String? = null,
    override val subtitle: String? = null,
) : GamingSettingItem

/** A row that opens another page. */
class GamingSettingPageLink(
    override val id: String,
    override val title: String,
    val page: suspend () -> GamingSettingsPage,
    val value: String? = null,
    override val subtitle: String? = null,
) : GamingSettingItem

/** A line of text that does nothing. */
class GamingSettingNote(override val id: String, override val title: String) : GamingSettingItem {
    override val subtitle: String? get() = null
}

/** The host's settings: where the tree starts. */
interface GamingSettings {
    suspend fun root(): GamingSettingsPage
}
