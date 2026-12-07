package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.ui.graphics.Color
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class NicknameColorsTest {
    private fun peer(byte: Int) = PeerId.of(ByteArray(PeerId.SIZE_IN_BYTES) { byte.toByte() })

    @Test
    fun aPhoneKeepsItsColourAndDifferentPhonesGetDifferentOnes() {
        val colours = (0 until 40).map { NicknameColors.of(peer(it), isDarkMode = false) }

        assertEquals(NicknameColors.of(peer(7), isDarkMode = false), NicknameColors.of(peer(7), isDarkMode = false))
        assertEquals(NicknameColors.light.toSet(), colours.toSet())
    }

    @Test
    fun aPhoneHasTheSameHueInLightAndDarkMode() {
        (0 until 40).forEach {
            val index = NicknameColors.light.indexOf(NicknameColors.of(peer(it), isDarkMode = false))
            assertEquals(NicknameColors.dark[index], NicknameColors.of(peer(it), isDarkMode = true))
        }
    }

    // Red is for the 112 and amber for the warnings (decision 0024); pink is too close to red.
    @Test
    fun noColourLooksLikeRedOrAmber() {
        (NicknameColors.light + NicknameColors.dark).forEach { colour ->
            val hue = hueOf(colour)
            assertTrue("$colour has the hue $hue", hue in MIN_HUE..MAX_HUE)
        }
    }

    // The nickname is read on the bubble of other people's messages: surfaceContainerHigh of each theme.
    @Test
    fun everyColourReadsOnItsBubbleAsAccessibilityAsks() {
        NicknameColors.light.forEach { assertTrue("$it", contrast(it, LIGHT_BUBBLE) >= MIN_CONTRAST) }
        NicknameColors.dark.forEach { assertTrue("$it", contrast(it, DARK_BUBBLE) >= MIN_CONTRAST) }
    }

    // The contrast ratio of WCAG 2: (lighter + 0.05) / (darker + 0.05), with the relative luminance of each colour.
    private fun contrast(
        first: Color,
        second: Color,
    ): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun relativeLuminance(colour: Color): Double {
        fun linear(channel: Float): Double =
            if (channel <= 0.03928f) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
        return 0.2126 * linear(colour.red) + 0.7152 * linear(colour.green) + 0.0722 * linear(colour.blue)
    }

    private fun hueOf(colour: Color): Float {
        val hsv = FloatArray(3)
        java.awt.Color.RGBtoHSB(
            (colour.red * 255).toInt(),
            (colour.green * 255).toInt(),
            (colour.blue * 255).toInt(),
            hsv,
        )
        return hsv[0] * 360
    }

    private companion object {
        const val MIN_CONTRAST = 4.5
        const val MIN_HUE = 70f
        const val MAX_HUE = 300f
        val LIGHT_BUBBLE = Color(0xFFE7E8EC)
        val DARK_BUBBLE = Color(0xFF1F2327)
    }
}
