package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.library.theme.EsDeDateTimeDisplay
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.applyTo
import dev.droidtop.library.theme.boolOrNull
import dev.droidtop.library.theme.esDeDateTimeDisplay
import dev.droidtop.library.theme.esDeDisplayRelative
import dev.droidtop.library.theme.esDeLetterCase
import dev.droidtop.library.theme.strOrNull
import kotlin.time.Clock
import kotlinx.coroutines.delay

/** Draws a theme's absolute or relative game date using the host's locale for absolute dates. */
@Composable
fun EsDeThemedDateTime(
    element: EsDeThemeElement,
    viewWidth: Dp,
    viewHeight: Dp,
    epochSeconds: Long,
    fontFamily: FontFamily?,
    releaseYear: Int? = null,
    formatDate: (epochSeconds: Long, format: String) -> String,
) {
    val metadata = element.strOrNull("metadata")
    val format = element.strOrNull("format") ?: "%Y-%m-%d"
    // Same real ":space:" blank-token convention (case-insensitive) as
    // EsDeThemedText -- decaffe's own gamelbl datetime uses it as its
    // defaultValue, which rendered the literal ":SPACE:" on-device for
    // any game with no release date. Real ES-DE does this substitution at
    // parse time (DateTimeComponent.cpp:354-357).
    val declaredDefault = element.strOrNull("defaultValue")
    val defaultValue = if (declaredDefault.equals(":space:", ignoreCase = true)) " " else declaredDefault
    // Real `displayRelative` (DateTimeComponent.cpp:368-372) -- implicitly
    // ON for `lastplayed`, overridable in both directions.
    val displayRelative = esDeDisplayRelative(metadata, element.boolOrNull("displayRelative"))
    // "now" only has to be current to the minute for the coarsest unit
    // this can print to be right, and a relative datetime is the only
    // consumer -- ticked on the same 30s cadence rather than per frame.
    val nowSeconds by produceState(Clock.System.now().epochSeconds, displayRelative) {
        while (displayRelative) {
            delay(30_000)
            value = Clock.System.now().epochSeconds
        }
    }
    val formatted = remember(epochSeconds, releaseYear, metadata, nowSeconds, displayRelative, defaultValue, format) {
        if (metadata == "releasedate" && epochSeconds == 0L && releaseYear != null && releaseYear in 1..9999) {
            return@remember releaseYear.toString()
        }
        when (val display = esDeDateTimeDisplay(epochSeconds, nowSeconds, displayRelative, defaultValue)) {
            is EsDeDateTimeDisplay.Literal -> display.text
            is EsDeDateTimeDisplay.Formatted -> runCatching {
                formatDate(display.epochSeconds, format)
            }.getOrNull()
        }
    }
    if (formatted.isNullOrBlank()) return
    // Real `letterCase`, the same four-value property and the same
    // TextComponent code path -- DateTimeComponent derives from
    // TextComponent, so its applyTheme inherits LETTER_CASE
    // (TextComponent.cpp:643-658, DateTimeComponent.cpp:341 calls
    // TextComponent::applyTheme). Unhandled here before.
    val cased = esDeLetterCase(element.strOrNull("letterCase"))?.applyTo(formatted) ?: formatted

    val color = element.valueOrNull<EsDeThemeValue.Color>("color")?.let { colorOf(it) } ?: Color.White
    val opacity = (element.valueOrNull<EsDeThemeValue.FloatValue>("opacity")?.value ?: 1f).coerceIn(0f, 1f)
    // Same real DateTimeComponent default (0.035) as EsDeThemedClock.
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.035f
    val fontSizeSp = with(LocalDensity.current) { (fontSizeFraction * esDeFontScreenSize(viewWidth, viewHeight).value).dp.toSp() }
    // Real background box. A `datetime` is NOT in clock mode, so it takes
    // `backgroundMargins` and never the clock's own padding pair
    // (DateTimeComponent.cpp:289 gates one on `!mClockMode` and :294 the
    // other on `mClockMode`), so a theme's clock padding never applies to
    // a date.
    val background = backgroundMarginsBoxOf(element, viewWidth, opacity)
    EsDeAlignedTextBlock(
        element = element,
        fontFamily = fontFamily,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        text = cased,
        color = color.copy(alpha = color.alpha * opacity),
        fontSizeSp = fontSizeSp,
        background = background,
    )
}
