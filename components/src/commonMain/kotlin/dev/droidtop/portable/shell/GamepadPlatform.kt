package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.theme.UiSound

/*
 * What the shell's menus, dialogs and text fields ask the platform (tracker #1002, Design A, step A3): `expect` here,
 * in portable/, which OniiDroid does not compile; OniiDroid defines each as a plain Android function of the same name
 * and package in gaming-ui/android-support, the way it answers ShellPlatform.kt. The native programs answer in
 * desktopNativeMain.
 */

/** Counts the times the person came back to the program's window; a pad focus holder places focus again on a change. */
@Composable
expect fun rememberFocusRecoverySignal(): Int

/** Plays one interface cue (Android: the theme's navigation sounds). A program with no sounds does nothing. */
expect fun playUiSound(sound: UiSound)

/** Dims what is behind the dialog this is drawn in to the scrim strength; outside a dialog, or with no window dim, nothing. */
@Composable
expect fun ModalScrim()

/** A press a touch affordance (a hint pill) sends, the same way a pad press arrives. */
@Composable
expect fun rememberGamepadTouch(): (GamepadAction) -> Unit

/** Says a line to the screen reader, where the platform has one; null where it has none. */
@Composable
expect fun rememberAccessibilityAnnouncer(): ((String) -> Unit)?

/** Whether a text field raises the program's keyboard when it takes focus (Android: KeyboardTargets). */
expect val raisesKeyboardWithFocus: Boolean

/** Whether a field drawn here types through the platform's own keyboard rather than the program's ([OwnFieldKeyboard]). */
@Composable
expect fun usesSystemKeyboard(): Boolean

/** The system's Back while a field is being typed in (Android: the back dispatcher); a program without one draws nothing. */
@Composable
expect fun HostBackHandler(onBack: () -> Unit)

/** The program's own keyboard under a field it serves ([usesSystemKeyboard] false); nothing where there is none. */
@Composable
expect fun OwnFieldKeyboard(modifier: Modifier = Modifier, active: Boolean = true)

/** The words a [MenuRow] says to a screen reader, in the program's language (Android: its string resources). */
@Composable
expect fun menuRowWords(title: String): MenuRowWords

/** Words shared by game detail screens (Android uses string resources). */
@Composable
internal expect fun gameDetailWords(): GameDetailWords

@Composable
internal expect fun permissionReviewWords(choice: String, effective: String): PermissionReviewWords
