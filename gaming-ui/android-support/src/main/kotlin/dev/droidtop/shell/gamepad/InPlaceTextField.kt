package dev.droidtop.shell.gamepad

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView

/** Adds Android's system Back and Droidtop's on-screen keyboard to the shared field. */
@Composable
fun InPlaceTextField(
    initial: String,
    hint: String,
    onDone: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    secret: Boolean = false,
    multiline: Boolean = false,
    search: Boolean = false,
) {
    val view = LocalView.current
    GamingInPlaceTextField(
        initial = initial,
        hint = hint,
        onDone = onDone,
        modifier = modifier,
        title = title,
        secret = secret,
        multiline = multiline,
        search = search,
        showKeyboardOnFocus = raisesKeyboardWithFocus,
        useSystemKeyboard = !KeyboardTargets.servesField(view.display?.displayId),
        systemBackHandler = { finish -> BackHandler(onBack = finish) },
        keyboardContent = { OwnFieldKeyboard() },
    )
}
