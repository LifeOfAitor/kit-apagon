package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/** Both modes read as the AA level of WCAG 2 asks: 4.5 for any text and 3 for the edge of what is touched. */
class ColorSchemesTest {
    private val schemes = mapOf("Rice" to RiceColors, "Diorama" to DioramaColors)

    @Test
    fun everyTextReadsOnEveryBackgroundItIsDrawnOn() =
        schemes.forEach { (name, colors) ->
            colors.textsOnBackgrounds().forEach { (text, background) ->
                assertContrast(MIN_TEXT_CONTRAST, text, background, name)
            }
        }

    @Test
    fun theEdgesOfFieldsAndButtonsAreSeen() =
        schemes.forEach { (name, colors) ->
            colors.plainBackgrounds().forEach { assertContrast(MIN_EDGE_CONTRAST, colors.outline, it, name) }
            assertContrast(MIN_EDGE_CONTRAST, colors.error, colors.errorContainer, name)
            assertContrast(MIN_EDGE_CONTRAST, colors.tertiary, colors.tertiaryContainer, name)
        }

    @Test
    fun theNicknamesReadOnTheCards() {
        NicknamePalette.dark.forEach {
            assertContrast(MIN_TEXT_CONTRAST, it, RiceColors.surfaceContainerHigh, "Rice")
        }
        NicknamePalette.light.forEach {
            assertContrast(MIN_TEXT_CONTRAST, it, DioramaColors.surfaceContainerHigh, "Diorama")
        }
    }

    // Red is for the 112 and amber for the warnings (decision 0024); pink is too close to red.
    @Test
    fun noNicknameLooksLikeRedOrAmber() =
        (NicknamePalette.light + NicknamePalette.dark).forEach { colour ->
            val hue = hueOf(colour)
            assertTrue("$colour has the hue $hue", hue in MIN_NICKNAME_HUE..MAX_NICKNAME_HUE)
        }

    @Test
    fun theSymbolReadsOnEveryMarker() =
        with(MarkerPalette) {
            listOf(red, teal, pink, green, orange, indigo, blue).forEach {
                assertContrast(MIN_TEXT_CONTRAST, symbol, it, "marker")
            }
        }

    // Pure black turns the pixels off on OLED screens, which saves battery (decision 0024).
    @Test
    fun theDarkModeIsPureBlack() {
        assertEquals(Color.Black, RiceColors.background)
        assertEquals(Color.Black, RiceColors.surface)
    }

    private fun ColorScheme.plainBackgrounds() =
        listOf(background, surface, surfaceContainerLow, surfaceContainer, surfaceContainerHigh)

    private fun ColorScheme.textsOnBackgrounds(): List<Pair<Color, Color>> {
        val onAnyBackground = listOf(onSurface, onSurfaceVariant, primary, tertiary, error)
        return plainBackgrounds().flatMap { background -> onAnyBackground.map { it to background } } +
            listOf(
                onSurface to surfaceContainerHighest,
                onSurfaceVariant to surfaceContainerHighest,
                onSurfaceVariant to secondaryContainer,
                onPrimary to primary,
                onPrimaryContainer to primaryContainer,
                onSecondary to secondary,
                onSecondaryContainer to secondaryContainer,
                onTertiary to tertiary,
                onTertiaryContainer to tertiaryContainer,
                onError to error,
                onErrorContainer to errorContainer,
                inverseOnSurface to inverseSurface,
                inversePrimary to inverseSurface,
            )
    }

    private fun assertContrast(
        minimum: Double,
        first: Color,
        second: Color,
        where: String,
    ) {
        val contrast = contrastOf(first, second)
        assertTrue("$where: $first on $second is $contrast", contrast >= minimum)
    }

    // The contrast ratio of WCAG 2: (lighter + 0.05) / (darker + 0.05).
    private fun contrastOf(
        first: Color,
        second: Color,
    ): Double {
        val a = first.luminance()
        val b = second.luminance()
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun hueOf(colour: Color): Float {
        val argb = colour.toArgb()
        val hsb = java.awt.Color.RGBtoHSB(argb shr 16 and 0xFF, argb shr 8 and 0xFF, argb and 0xFF, null)
        return hsb[0] * DEGREES
    }

    private companion object {
        const val MIN_TEXT_CONTRAST = 4.5
        const val MIN_EDGE_CONTRAST = 3.0
        const val MIN_NICKNAME_HUE = 70f
        const val MAX_NICKNAME_HUE = 300f
        const val DEGREES = 360
    }
}
