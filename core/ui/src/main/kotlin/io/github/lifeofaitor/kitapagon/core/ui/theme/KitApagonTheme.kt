package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.ui.R

// Each colour has one meaning across the app: blue to move around, amber to warn, red only for the 112 and what is
// urgent. Tertiary is the amber of the warnings, a role Material leaves free.
private val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF9ECAFF),
        onPrimary = Color(0xFF003258),
        primaryContainer = Color(0xFF00497D),
        onPrimaryContainer = Color(0xFFD1E4FF),
        secondary = Color(0xFFBBC7DB),
        onSecondary = Color(0xFF253140),
        secondaryContainer = Color(0xFF2B3A4C),
        onSecondaryContainer = Color(0xFFD7E3F7),
        tertiary = Color(0xFFF5BD52),
        onTertiary = Color(0xFF422C00),
        tertiaryContainer = Color(0xFF5E4200),
        onTertiaryContainer = Color(0xFFFFDEA8),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        // Pure black turns the pixels off on OLED screens, which saves battery in dark mode.
        background = Color.Black,
        onBackground = Color(0xFFE2E2E6),
        surface = Color.Black,
        onSurface = Color(0xFFE2E2E6),
        surfaceVariant = Color(0xFF43474E),
        onSurfaceVariant = Color(0xFFC3C7CF),
        outline = Color(0xFF8D9199),
        outlineVariant = Color(0xFF43474E),
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF111316),
        surfaceContainer = Color(0xFF16191D),
        surfaceContainerHigh = Color(0xFF1F2327),
        surfaceContainerHighest = Color(0xFF2A2E33),
    )

private val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF0F5D9C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1E4FF),
        onPrimaryContainer = Color(0xFF001D36),
        secondary = Color(0xFF535F70),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD7E3F7),
        onSecondaryContainer = Color(0xFF101C2B),
        tertiary = Color(0xFF7C5800),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDEA8),
        onTertiaryContainer = Color(0xFF271900),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        background = Color(0xFFFDFCFF),
        onBackground = Color(0xFF1A1C1E),
        surface = Color(0xFFFDFCFF),
        onSurface = Color(0xFF1A1C1E),
        surfaceVariant = Color(0xFFDFE2EB),
        onSurfaceVariant = Color(0xFF43474E),
        outline = Color(0xFF73777F),
        outlineVariant = Color(0xFFC3C7CF),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF3F3F7),
        surfaceContainer = Color(0xFFEDEDF1),
        surfaceContainerHigh = Color(0xFFE7E8EC),
        surfaceContainerHighest = Color(0xFFE2E2E6),
    )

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

// Squarer than the default, so what leads to another screen looks unlike the round buttons that act.
private val AppShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
    )

/**
 * Theme of the whole app. Dynamic colours are deliberately not used, so every phone shows the
 * same tested, high-contrast palette.
 */
@Composable
fun KitApagonTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
