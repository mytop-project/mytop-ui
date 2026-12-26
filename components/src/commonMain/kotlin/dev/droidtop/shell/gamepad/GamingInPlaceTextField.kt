package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

/** The in-row editor shared by Gaming Mode hosts. The host supplies its keyboard and system Back integration. */
@Composable
fun GamingInPlaceTextField(
    initial: String,
    hint: String,
    onDone: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    secret: Boolean = false,
    multiline: Boolean = false,
    search: Boolean = false,
    showKeyboardOnFocus: Boolean = false,
    useSystemKeyboard: Boolean = true,
    systemBackHandler: @Composable (() -> Unit) -> Unit = {},
    onFinishFromInput: () -> Unit = {},
    keyboardContent: @Composable () -> Unit = {},
    commitLabel: String? = null,
) {
    var text by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var finished by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    fun finish(fromInput: Boolean = false) {
        if (finished) return
        finished = true
        keyboard?.hide()
        if (fromInput) onFinishFromInput()
        onDone(text.text)
    }
    fun showKeyboard() {
        if (useSystemKeyboard) keyboard?.show()
    }
    LaunchedEffect(Unit) {
        requestFocusWhenAttached(focus, title ?: "Text field")
        showKeyboard()
    }
    systemBackHandler { finish(fromInput = true) }
    Column(modifier.fillMaxWidth()) {
        title?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelLarge,
                color = MenuTokens.OnSurfaceMuted,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Box(
            modifier = Modifier
                .padding(top = if (title != null) 4.dp else 0.dp)
                .fillMaxWidth()
                .clip(Corners.Crisp)
                .background(MenuTokens.SurfaceSelected)
                .focusRing(true, Corners.Crisp)
                .padding(12.dp),
        ) {
            if (text.text.isEmpty()) {
                Text(
                    hint,
                    color = MenuTokens.Placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = !multiline,
                keyboardOptions = KeyboardOptions(
                    imeAction = when {
                        multiline -> ImeAction.Default
                        search -> ImeAction.Search
                        else -> ImeAction.Done
                    },
                    showKeyboardOnFocus = showKeyboardOnFocus,
                ),
                keyboardActions = KeyboardActions(onDone = { finish(fromInput = true) }, onSearch = { finish(fromInput = true) }),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MenuTokens.OnSurface),
                cursorBrush = SolidColor(MenuTokens.Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = title ?: hint }
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        if (!multiline && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
                            if (event.type == KeyEventType.KeyUp) finish(fromInput = true)
                            true
                        } else false
                    }
                    .onFocusChanged { state ->
                        if (state.isFocused) hadFocus = true else if (hadFocus) finish()
                    }
                    // After the field: the keys it types never reach here, only the pad's.
                    .onPad { press ->
                        when (press.action) {
                            GamepadAction.B -> {
                                finish(fromInput = true)
                                true
                            }
                            // Off a one-line field the list moves on as usual: the text is kept and the press passes.
                            GamepadAction.UP, GamepadAction.DOWN -> {
                                if (!multiline) finish()
                                false
                            }
                            GamepadAction.A -> {
                                showKeyboard()
                                true
                            }
                            else -> false
                        }
                    },
            )
        }
        if (commitLabel != null) {
            TextButton(onClick = { finish(fromInput = true) }) { Text(commitLabel) }
        }
        keyboardContent()
    }
}
