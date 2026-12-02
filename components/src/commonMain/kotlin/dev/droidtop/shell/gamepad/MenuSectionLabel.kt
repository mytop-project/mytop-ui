package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A group label: a real section marker, not another grey title competing with the rows. */
@Composable
fun MenuSectionLabel(text: String, modifier: Modifier = Modifier) {
    // In a pane (the Quick Menu's tabs) a label sits on a hairline, closer to its rows and a step smaller
    // (DroidDeck's compact SettingsGroup, mytop-project/tracker#363): the pane holds more rows.
    if (LocalShellWindow.current.inPane) {
        Column(modifier.padding(top = 10.dp, bottom = 4.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(MenuTokens.SectionLabel.copy(alpha = 0.3f)))
            Text(
                text.labelCase(),
                color = MenuTokens.SectionLabel,
                style = TypeRole.sectionLabel.copy(fontSize = 11.sp),
                modifier = Modifier.padding(top = 6.dp, start = 4.dp).semantics { heading() },
            )
        }
        return
    }
    Text(
        text.labelCase(),
        color = MenuTokens.SectionLabel,
        style = TypeRole.sectionLabel,
        modifier = modifier.semantics { heading() }.padding(top = 18.dp, bottom = 6.dp, start = 4.dp),
    )
}
