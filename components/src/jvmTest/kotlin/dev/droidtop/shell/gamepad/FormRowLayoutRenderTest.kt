package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.droidtop.lib.ui.tokens.defaultGamingPalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shared settings row ([MenuRow]) with the controls that take the most room (a slider and a touch stepper) in
 * phone-width windows at large text and in a wide console window, in the dark and light built-in palettes. A row must
 * keep its title readable, keep both stepper arrows a whole touch target inside the row, and step its value from a tap
 * or a controller press. Synthetic settings only.
 */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class FormRowLayoutRenderTest {
    private data class Fixture(val name: String, val w: Int, val h: Int, val fontScale: Float, val pad: Boolean)

    private val compactPhone = Fixture("compact phone", 360, 780, 1.3f, pad = false)
    private val compactLargeText = Fixture("compact phone, largest text", 360, 780, 2.0f, pad = false)
    private val narrowPhone = Fixture("narrow phone", 320, 640, 1.0f, pad = false)
    private val wideConsole = Fixture("wide console", 1280, 720, 1.0f, pad = true)
    private val wideTouch = Fixture("wide touch tablet, upright", 800, 1280, 1.3f, pad = false)

    @Test fun compactDark() = check(compactPhone, light = false)
    @Test fun compactLight() = check(compactPhone, light = true)
    @Test fun compactLargestTextDark() = check(compactLargeText, light = false)
    @Test fun compactLargestTextLight() = check(compactLargeText, light = true)
    @Test fun narrowPhoneDark() = check(narrowPhone, light = false)
    @Test fun wideConsoleDark() = check(wideConsole, light = false)
    @Test fun wideConsoleLight() = check(wideConsole, light = true)
    @Test fun wideTouchLight() = check(wideTouch, light = true)

    private fun check(f: Fixture, light: Boolean) {
        val label = "${f.name}, ${if (light) "light" else "dark"}"
        val window = ShellWindow(f.w, f.h, padPresent = f.pad)
        var brightness by mutableIntStateOf(60)
        var vibration by mutableIntStateOf(1)
        val vibrationWords = listOf("Off", "Gentle", "Strong", "Strongest")
        val previousPalette = ComponentTheme.palette
        ComponentTheme.palette = PaletteColors(defaultGamingPalette(light))
        val scene = ImageComposeScene(f.w, f.h, Density(1f, f.fontScale)) {
            CompositionLocalProvider(LocalShellWindow provides window, LocalValueColumnWidth provides MenuTokens.ValueColumnMinWidth) {
                MaterialTheme(typography = DroidtopTypography) {
                    Column(
                        Modifier.fillMaxSize().background(MenuTokens.Ground).padding(horizontal = window.edgePadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MenuRow(
                            title = "Screen brightness",
                            modifier = Modifier.testTag("slider row"),
                            value = brightness.toString(),
                            adjustable = true,
                            sliderFraction = brightness / 100f,
                            icon = null,
                            onClick = {},
                            onAdjust = { brightness = (brightness + it * 5).coerceIn(0, 100) },
                        )
                        MenuRow(
                            title = "Controller vibration",
                            modifier = Modifier.testTag("choice row"),
                            value = vibrationWords[vibration],
                            adjustable = true,
                            selected = true,
                            onClick = {},
                            onAdjust = { vibration = (vibration + it).coerceIn(0, vibrationWords.lastIndex) },
                        )
                        MenuRow(
                            title = "Show button hints",
                            modifier = Modifier.testTag("switch row"),
                            switchOn = true,
                            onClick = {},
                        )
                    }
                }
            }
        }
        fun flatten(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun tagged(tag: String): Rect = nodes().first { it.config.getOrNull(SemanticsProperties.TestTag) == tag }.boundsInRoot
        fun text(t: String): SemanticsNode = nodes().first { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == t } == true }
        fun described(d: String): SemanticsNode? = nodes().firstOrNull { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(d) == true }
        fun layout(n: SemanticsNode): TextLayoutResult {
            val results = mutableListOf<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
            return results.single()
        }
        fun render() { repeat(20) { scene.render(it * 16_000_000L).close() } }
        try {
            render()
            for (tag in listOf("slider row", "choice row", "switch row")) {
                val row = tagged(tag)
                assertTrue(row.left >= 0f && row.right <= f.w + 0.5f, "$label: $tag stays inside the window ($row)")
            }
            for (title in listOf("Screen brightness", "Controller vibration", "Show button hints")) {
                val node = text(title)
                val result = layout(node)
                // Cut text is ellipsized (the row's titles end in an ellipsis rather than clip); the layout's own overflow
                // flag is not used, as a headless render reports line-height overflow for text that fits.
                val cut = (0 until result.lineCount).any { result.isLineEllipsized(it) }
                assertTrue(!cut, "$label: \"$title\" is shown whole, not cut (width ${node.boundsInRoot.width}, ${result.lineCount} lines)")
                val lines = if (f.fontScale > 1.3f) 3 else 2
                assertTrue(result.lineCount <= lines, "$label: \"$title\" takes at most $lines lines, not one word a line (${result.lineCount})")
            }
            // A touch-first window draws a real target either side of a stepped value; a controller window does not.
            for ((tag, setting) in listOf("slider row" to "Screen brightness", "choice row" to "Controller vibration")) {
                val row = tagged(tag)
                val decrease = described("Decrease $setting")
                val increase = described("Increase $setting")
                if (!window.touchFirst) {
                    assertTrue(decrease == null && increase == null, "$label: a controller window has no touch arrows")
                    continue
                }
                for (arrow in listOfNotNull(decrease, increase)) {
                    val b = arrow.boundsInRoot
                    assertTrue(b.width >= window.minTouchTarget.value - 0.5f && b.height >= window.minTouchTarget.value - 0.5f,
                        "$label: ${arrow.config.getOrNull(SemanticsProperties.ContentDescription)} is a whole touch target ($b)")
                    assertTrue(b.left >= row.left - 0.5f && b.right <= row.right + 0.5f, "$label: the arrow is inside its row ($b in $row)")
                }
                assertTrue(decrease != null && increase != null, "$label: both arrows are drawn on $tag")
            }
            // Where the controls go: one line where there is room, under the title where there is not.
            val sliderTitle = text("Screen brightness").boundsInRoot
            val sliderValue = text(brightness.toString()).boundsInRoot
            val stacked = sliderValue.top >= sliderTitle.bottom - 0.5f
            val roomy = window.widthClass != ShellWidthClass.COMPACT && f.fontScale <= 1.3f
            if (window.compact) assertTrue(stacked, "$label: a phone-width row puts its slider under its title ($sliderValue under $sliderTitle)")
            if (roomy) assertTrue(!stacked, "$label: a wide row keeps its slider beside its title")
            val switchTitle = text("Show button hints").boundsInRoot
            val switchRow = tagged("switch row")
            assertTrue(switchRow.height < switchTitle.height * 3 + 60f, "$label: a switch row stays one line ($switchRow)")

            // Interaction: a tap on an arrow and a controller step both reach onAdjust through the row.
            if (window.touchFirst) {
                val increase = described("Increase Screen brightness")!!
                assertTrue(increase.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true, "$label: increase is tappable")
                render()
                assertEquals(65, brightness, "$label: a tap steps the slider")
                val decrease = described("Decrease Controller vibration")!!
                assertTrue(decrease.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true, "$label: decrease is tappable")
                render()
                assertEquals(0, vibration, "$label: a tap steps the choice")
                assertTrue(nodes().any { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "65" } == true },
                    "$label: the new value is drawn")
            } else {
                // The selected adjustable row shows its value between the stepper marks a controller uses.
                assertTrue(nodes().any { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "‹ Gentle ›" } == true },
                    "$label: the selected row says Left and Right step it")
            }
        } finally {
            scene.close()
            ComponentTheme.palette = previousPalette
        }
    }
}
