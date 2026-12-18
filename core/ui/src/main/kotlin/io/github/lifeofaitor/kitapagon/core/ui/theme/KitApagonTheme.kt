package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.ui.R

// Atkinson Hyperlegible, of the Braille Institute, tells apart the letters that are easy to confuse: it is read
// better in a hurry or with poor eyesight. Only the two weights the app uses travel inside it.
private val AtkinsonHyperlegible =
    FontFamily(
        Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
        Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold),
    )

private fun TextStyle.inAtkinson(weight: FontWeight): TextStyle =
    copy(fontFamily = AtkinsonHyperlegible, fontWeight = weight)

// The sizes of Material are kept; titles go bold, so they stand out from the text at a glance.
private val AppTypography: Typography =
    Typography().run {
        Typography(
            displayLarge = displayLarge.inAtkinson(FontWeight.Bold),
            displayMedium = displayMedium.inAtkinson(FontWeight.Bold),
            displaySmall = displaySmall.inAtkinson(FontWeight.Bold),
            headlineLarge = headlineLarge.inAtkinson(FontWeight.Bold),
            headlineMedium = headlineMedium.inAtkinson(FontWeight.Bold),
            headlineSmall = headlineSmall.inAtkinson(FontWeight.Bold),
            titleLarge = titleLarge.inAtkinson(FontWeight.Bold),
            titleMedium = titleMedium.inAtkinson(FontWeight.Bold),
            titleSmall = titleSmall.inAtkinson(FontWeight.Bold),
            bodyLarge = bodyLarge.inAtkinson(FontWeight.Normal),
            bodyMedium = bodyMedium.inAtkinson(FontWeight.Normal),
            bodySmall = bodySmall.inAtkinson(FontWeight.Normal),
            labelLarge = labelLarge.inAtkinson(FontWeight.Bold),
            labelMedium = labelMedium.inAtkinson(FontWeight.Bold),
            labelSmall = labelSmall.inAtkinson(FontWeight.Bold),
        )
    }

// Two corners for the whole app: 8 dp for what is small, such as a text field or a filter, and 12 dp for the rest.
private val SmallCorner = RoundedCornerShape(8.dp)
private val LargeCorner = RoundedCornerShape(12.dp)
private val AppShapes =
    Shapes(
        extraSmall = SmallCorner,
        small = SmallCorner,
        medium = LargeCorner,
        large = LargeCorner,
        extraLarge = LargeCorner,
    )

/**
 * Theme of the whole app: "Rice" in dark mode and "Diorama" in light mode (decision 0030). Dynamic colours are
 * deliberately not used, so every phone shows the same tested, high-contrast palettes.
 */
@Composable
fun KitApagonTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) RiceColors else DioramaColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
