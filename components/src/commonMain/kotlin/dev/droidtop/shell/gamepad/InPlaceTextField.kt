package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Adds the platform's system Back ([HostBackHandler]) and the program's own keyboard ([OwnFieldKeyboard]) to the shared field. */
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
    commitLabel: String? = null,
) {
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
        useSystemKeyboard = usesSystemKeyboard(),
        systemBackHandler = { finish -> HostBackHandler(onBack = finish) },
        keyboardContent = { OwnFieldKeyboard() },
        commitLabel = commitLabel,
    )
}
