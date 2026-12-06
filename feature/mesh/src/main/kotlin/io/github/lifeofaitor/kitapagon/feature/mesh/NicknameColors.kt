package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.ui.graphics.Color
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId

/**
 * A colour for each nickname in the chat, so a conversation is easier to follow. It comes from the phone's
 * identifier, so it stays the same while that phone keeps its identity. There is no red or amber, which mean the 112
 * and the warnings (decision 0024), and the nickname is always written next to it, for people who do not tell
 * colours apart. Four hues that look clearly different are better than more that look alike.
 */
internal object NicknameColors {
    /** Dark tones that read on the light bubble of other people's messages. */
    val light = listOf(Color(0xFF0D47A1), Color(0xFF00695C), Color(0xFF1B5E20), Color(0xFF6A1B9A))

    /** The same hues, light, for the dark bubble of dark mode. */
    val dark = listOf(Color(0xFF90CAF9), Color(0xFF80CBC4), Color(0xFFA5D6A7), Color(0xFFCE93D8))

    // The identifier is the start of a SHA-256, so its first byte is spread evenly. Its hash code is not: it
    // multiplies by 31, and divided by four it would give most phones the same colour.
    fun of(
        peer: PeerId,
        isDarkMode: Boolean,
    ): Color = (if (isDarkMode) dark else light)[(peer.toByteArray().first().toInt() and BYTE_MASK) % light.size]

    private const val BYTE_MASK = 0xFF
}
