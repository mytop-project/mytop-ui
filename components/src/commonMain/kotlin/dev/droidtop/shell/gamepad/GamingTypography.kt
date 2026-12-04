package dev.droidtop.shell.gamepad

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/**
 * Whether a font draws no lower case: every small letter as wide as its capital, in a face that is not monospaced
 * ([width] measures one character). A theme font like that (Art Book Next's) is fine for headings and labels but turns
 * a URL, a plugin's name or a version into capitals, so the roles that carry data keep droidtop's own face
 * (mytop-project/tracker#532). Pure, for the tests.
 */
fun isCapsOnlyFont(width: (Char) -> Float): Boolean =
    ('a'..'z').all { width(it) == width(it.uppercaseChar()) } && width('i') != width('m')

/**
 * droidtop's type scale in the theme's faces. The theme's body face goes to the label and title roles (the chrome), and
 * to the data roles (a row's name, its value, prose) too unless it is [capsOnly]: then those keep droidtop's own face, so
 * data is never shown in capitals the person did not write.
 */
fun Typography.withFamilies(body: FontFamily?, display: FontFamily?, capsOnly: Boolean = false): Typography {
    if (body == null && display == null) return this
    fun TextStyle.inFamily(family: FontFamily?) = if (family == null) this else copy(fontFamily = family)
    val data = if (capsOnly) null else body
    return copy(
        displayLarge = displayLarge.inFamily(display),
        displayMedium = displayMedium.inFamily(display),
        displaySmall = displaySmall.inFamily(display),
        headlineLarge = headlineLarge.inFamily(display),
        headlineMedium = headlineMedium.inFamily(display),
        headlineSmall = headlineSmall.inFamily(display),
        titleLarge = titleLarge.inFamily(body),
        titleMedium = titleMedium.inFamily(data),
        titleSmall = titleSmall.inFamily(body),
        bodyLarge = bodyLarge.inFamily(data),
        bodyMedium = bodyMedium.inFamily(data),
        bodySmall = bodySmall.inFamily(data),
        labelLarge = labelLarge.inFamily(body),
        labelMedium = labelMedium.inFamily(body),
        labelSmall = labelSmall.inFamily(body),
    )
}
