package dev.droidtop.shell.gamepad

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.input.padSelectable

@Composable
fun DevicesScreen(state: DevicesState, host: DevicesHost, modifier: Modifier = Modifier) {
    val session = (state as? DevicesState.Pairing)?.sessionId
    if (session != null) {
        DisposableEffect(host, session) {
            onDispose { host.disposeSession(session) }
        }
    }
    val title = when (state) {
        is DevicesState.Network, is DevicesState.Pairing, is DevicesState.Ended,
        is DevicesState.Success -> "Pair a device"
        else -> "Devices"
    }
    val step = (state as? DevicesState.Pairing)?.step
    key(state::class, session, step?.let { it::class }, (state as? DevicesState.Details)?.forget?.let { it::class }) {
        val window = LocalShellWindow.current
        val rows = state.rows()
        val firstAction = rows.indexOfFirst { it is DeviceRow.Action }
        val firstFocus = remember { FocusRequester() }
        // The first action is the safe choice on a confirmation. Request it once per
        // screen/step, not on every address/code edit or nearby-device update.
        LaunchedEffect(firstAction >= 0) {
            if (firstAction >= 0) requestFocusWhenAttached(firstFocus, "Devices")
        }
        Column(
            modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = window.edgePadding, vertical = Space.Lg),
            verticalArrangement = Arrangement.spacedBy(Space.Md),
        ) {
            Text(title, style = TypeRole.screenTitle, color = MenuTokens.OnSurface)
            rows.forEachIndexed { index, row ->
                when (row) {
                    is DeviceRow.Note -> Text(row.text, style = TypeRole.body, color = MenuTokens.OnSurface,
                        modifier = Modifier.widthIn(max = Measure.bodyMaxWidth))
                    is DeviceRow.Qr -> Image(row.image, "Pairing invitation", Modifier.size(224.dp))
                    is DeviceRow.Action -> key(row.event) {
                        var focused by remember { mutableStateOf(false) }
                        Text(
                            row.label,
                            Modifier.fillMaxWidth()
                                .then(if (index == firstAction) Modifier.focusRequester(firstFocus) else Modifier)
                                .heightIn(min = window.pressTarget)
                                .padSelectable(onFocus = { focused = it }, onPress = { host.dispatch(state, row.event) })
                                .selectionFrame(focused, MenuTokens.RowShape, rest = MenuTokens.Card, row = true)
                                .padding(Space.Lg),
                            style = TypeRole.rowTitle, color = MenuTokens.OnSurface,
                        )
                    }
                    is DeviceRow.Field -> key(row.label) {
                        var focused by remember { mutableStateOf(false) }
                        val keyboard = LocalSoftwareKeyboardController.current
                        Text(row.label, style = TypeRole.supporting, color = MenuTokens.OnSurfaceMuted)
                        BasicTextField(
                            value = row.value,
                            onValueChange = { host.dispatch(state, row.change(it)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = window.pressTarget)
                                .onPad { press ->
                                    if (press.action == GamepadAction.A && keyboard != null) {
                                        keyboard.show()
                                        true
                                    } else false
                                }
                                .onFocusChanged { focused = it.isFocused }
                                .selectionFrame(focused, MenuTokens.RowShape, rest = MenuTokens.Card)
                                .semantics { contentDescription = row.label }.padding(Space.Lg),
                            singleLine = true,
                            textStyle = TypeRole.body.copy(color = MenuTokens.OnSurface),
                            cursorBrush = SolidColor(MenuTokens.Accent),
                        )
                    }
                }
            }
        }
    }
}
