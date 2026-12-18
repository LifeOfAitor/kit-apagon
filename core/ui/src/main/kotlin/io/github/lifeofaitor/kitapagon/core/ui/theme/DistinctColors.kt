package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The colours that tell the nicknames of a chat apart. There is no red or amber, which mean the 112 and the warnings
 * (decision 0024). Four hues that look clearly different are better than more that look alike.
 */
object NicknamePalette {
    /** Dark tones that read on the light cards. */
    val light = listOf(Color(0xFF0D47A1), Color(0xFF00695C), Color(0xFF1B5E20), Color(0xFF6A1B9A))

    /** The same hues, in the same order, for the cards of dark mode. */
    val dark = listOf(RicePalette.blue, RicePalette.teal, RicePalette.green, RicePalette.mauve)
}

/**
 * The colours of the place markers, the same in both modes: a white symbol is drawn on each of them, so they are all
 * dark enough to read it.
 */
object MarkerPalette {
    val symbol = Color.White
    val red = Color(0xFFC62828)
    val teal = Color(0xFF00695C)
    val pink = Color(0xFFAD1457)
    val green = Color(0xFF2E7D32)
    val orange = Color(0xFFBF360C)
    val indigo = Color(0xFF283593)
    val blue = Color(0xFF1565C0)
}
