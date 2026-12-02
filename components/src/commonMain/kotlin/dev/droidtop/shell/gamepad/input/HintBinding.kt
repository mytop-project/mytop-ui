package dev.droidtop.shell.gamepad.input

/**
 * One promise a hint row can make: [action] does [label] -- but only
 * while [bound] holds, because a hint row is this shell's touch control
 * surface and a hint that names an action nothing handles is a promise
 * the screen does not keep (docs/SPEC.md 7j, "a hint row promises only
 * what dispatches"; the 2026-09-24 UI pass, H8).
 *
 * The condition is a function, not a boolean captured at composition
 * time, so a row built from bindings re-reads it when the state it
 * depends on changes (which item is under the cursor, whether the list
 * it acts on is empty, whether a permission was granted) rather than
 * trusting the caller to recompose for it.
 */
class HintBinding(
    val action: GamepadAction,
    val label: String,
    val bound: () -> Boolean = { true },
)

/**
 * The bindings whose conditions hold right now, as the plain
 * action-and-label pairs [TouchHintBar] draws. One shared answer to
 * "what may this row promise", so per-screen rows stop hand-writing
 * their own filter/build blocks.
 */
fun activeHintPairs(bindings: List<HintBinding>): List<Pair<GamepadAction, String>> =
    bindings.filter { it.bound() }.map { it.action to it.label }

/**
 * The two menus every Gaming screen has, as the pills its footer begins with
 * (docs/SPEC.md 7j, "Gaming controls", mytop-project/tracker#273): Start is the
 * left menu (navigation), R2 the Quick Menu (quick management). One list for
 * every row that names them: the shell's footer, a layer that keeps them
 * reachable, the end of a theme's own help row on Retro Games (mytop-project/tracker#510).
 */
val ShellMenuHints: List<HintBinding> = listOf(
    HintBinding(GamepadAction.START, "Menu"),
    HintBinding(GamepadAction.R2, "Quick Menu"),
)

/** The system browser selects a system and can open either shell menu. */
val SystemBrowserHints: List<HintBinding> = listOf(HintBinding(GamepadAction.A, "Select")) + ShellMenuHints

/** Themed game-list shortcuts. The host names the action it provides for Select and A. */
fun themedGameListHints(
    gameUnderCursor: () -> Boolean,
    confirmLabel: String = "Launch",
    listOptionsLabel: String = "List options",
    backAvailable: () -> Boolean = { true },
): List<HintBinding> = listOf(
    HintBinding(GamepadAction.A, confirmLabel, gameUnderCursor),
    HintBinding(GamepadAction.Y, "Info", gameUnderCursor),
    HintBinding(GamepadAction.X, "Favorite", gameUnderCursor),
    HintBinding(GamepadAction.SELECT, listOptionsLabel),
    HintBinding(GamepadAction.B, "Back", backAvailable),
) + ShellMenuHints
