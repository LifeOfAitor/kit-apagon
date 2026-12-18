package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.ui.graphics.Color
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.ui.theme.NicknamePalette

/**
 * A colour for each nickname in the chat, so a conversation is easier to follow. It comes from the phone's
 * identifier, so it stays the same while that phone keeps its identity. The nickname is always written next to it, for
 * people who do not tell colours apart.
 */
internal object NicknameColors {
    // The identifier is the start of a SHA-256, so its first byte is spread evenly. Its hash code is not: it
    // multiplies by 31, and divided by four it would give most phones the same colour.
    fun of(
        peer: PeerId,
        isDarkMode: Boolean,
    ): Color {
        val colours = if (isDarkMode) NicknamePalette.dark else NicknamePalette.light
        return colours[(peer.toByteArray().first().toInt() and BYTE_MASK) % colours.size]
    }

    private const val BYTE_MASK = 0xFF
}
