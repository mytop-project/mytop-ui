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
