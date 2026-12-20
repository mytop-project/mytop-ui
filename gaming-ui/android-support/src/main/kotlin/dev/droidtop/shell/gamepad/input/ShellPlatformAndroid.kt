package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView

/** The root view as the window token ([rememberHostWindowToken] is `expect` in mytop-ui). */
@Composable
fun rememberHostWindowToken(): Any? = LocalView.current.rootView

/** The configuration's screen width in dp ([hostScreenWidthDp] is `expect` in mytop-ui). */
@Composable
fun hostScreenWidthDp(): Int = LocalConfiguration.current.screenWidthDp
