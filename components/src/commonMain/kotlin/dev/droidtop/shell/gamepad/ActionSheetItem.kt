package dev.droidtop.shell.gamepad

/** What an action sheet lists: its rows, and the headings and notes between them that the cursor passes over. */
sealed interface ActionSheetItem

fun gamingFavouriteActionLabel(favourite: Boolean): String =
    if (favourite) "Remove from favourites" else "Add to favourites"

/**
 * One row of an action sheet: what it is called, a line under it when the name needs one, and what A on it does;
 * null where the row states something and has nothing to do (a version already open). [danger] draws a row that
 * loses something in the danger look (docs/SPEC.md 7k).
 */
class ActionRow(
    val title: String,
    val detail: String? = null,
    val danger: Boolean = false,
    /** A job this row stands for: its bar under the title, as on every job row (show, then say: mytop-project/tracker#738). */
    val progress: Float? = null,
    val look: dev.droidtop.library.settings.JobLook? = dev.droidtop.library.settings.JobLook.of(progress),
    /** An option the row turns on or off: its state as a switch in the value column. Null: not an option. */
    val switchOn: Boolean? = null,
    // Last, so a row's action can follow it as a trailing lambda.
    val onSelect: (() -> Unit)?,
) : ActionSheetItem

/**
 * A row whose value is typed in the row itself (owner, 2026-11-19, mytop-project/tracker#954 item 12: no editor and no
 * panel): it shows [title] and [value] ([hint] while blank); A or a tap turns it into an inline text field, and when
 * the person is done [onDone] gets the text, with the sheet still open.
 */
class ActionTextRow(
    val title: String,
    val value: String,
    val hint: String = "Type here",
    val detail: String? = null,
    val secret: Boolean = false,
    val search: Boolean = false,
    val onDone: (String) -> Unit,
) : ActionSheetItem

/** A heading over the rows that follow it, named in the section-label style. */
class ActionHeading(val title: String) : ActionSheetItem

/** A line of text between rows (a status, a fact about the thing); the cursor never stops on it. */
class ActionNote(val text: String) : ActionSheetItem
