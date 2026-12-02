package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

/** Shared search panel. The host supplies its window input and any keyboard insets. */
@Composable
fun GamingSearchPanel(
    title: String,
    modifier: Modifier = Modifier,
    viewport: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.width(LocalShellWindow.current.panelWidth(560.dp))
            .then(modifier)
            .clip(MenuTokens.OverlayShape)
            .background(MenuTokens.OverlaySurface)
            .then(viewport)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MenuTokens.OnSurface,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

@Composable
fun GamingSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    onSubmit: (() -> Unit)? = null,
    submitWithConfirm: Boolean = true,
) {
    val style = MaterialTheme.typography.bodyLarge
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = if (onSubmit == null) KeyboardActions.Default else KeyboardActions(onSearch = { onSubmit() }),
        textStyle = style.copy(color = MenuTokens.OnSurface),
        cursorBrush = SolidColor(MenuTokens.Accent),
        decorationBox = { inner ->
            Box {
                if (value.text.isEmpty()) Text(placeholder, style = style, color = MenuTokens.OnSurfaceMuted)
                inner()
            }
        },
        modifier = Modifier.fillMaxWidth().then(modifier)
            .then(if (onSubmit == null || !submitWithConfirm) Modifier else Modifier.onPad(preview = true) { press ->
                if (press.action != GamepadAction.A) return@onPad false
                onSubmit()
                true
            })
            .onFocusChanged { focused = it.isFocused }
            .focusRing(focused, Corners.Crisp)
            .clip(Corners.Crisp)
            .background(MenuTokens.SurfaceSelected)
            .padding(12.dp),
    )
}
