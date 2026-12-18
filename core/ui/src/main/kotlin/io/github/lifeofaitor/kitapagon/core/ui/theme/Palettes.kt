package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The dark mode, "Rice" (decision 0030): the Mocha palette of Catppuccin (MIT) over pure black, which turns the pixels
 * off on OLED screens and saves battery. The last three are blends of its colours with [crust], for blocks of colour.
 */
internal object RicePalette {
    val text = Color(0xFFCDD6F4)
    val subtext = Color(0xFFBAC2DE)
    val overlay = Color(0xFF7F849C)
    val surface2 = Color(0xFF585B70)
    val surface1 = Color(0xFF45475A)
    val surface0 = Color(0xFF313244)
    val base = Color(0xFF1E1E2E)
    val mantle = Color(0xFF181825)
    val crust = Color(0xFF11111B)
    val blue = Color(0xFF89B4FA)
    val teal = Color(0xFF94E2D5)
    val green = Color(0xFFA6E3A1)
    val mauve = Color(0xFFCBA6F7)
    val yellow = Color(0xFFF9E2AF)
    val red = Color(0xFFF38BA8)
    val deepBlue = Color(0xFF333F59)
    val deepYellow = Color(0xFF3F3B39)
    val deepRed = Color(0xFF503342)
}

/** The light mode, "Diorama" (decision 0030): warm paper, cards lighter than it and pastel blocks of colour. */
internal object DioramaPalette {
    val ink = Color(0xFF3A3128)
    val softInk = Color(0xFF5F5446)
    val pencil = Color(0xFF857763)
    val seam = Color(0xFFE0D3BD)
    val sand = Color(0xFFF1E7D6)
    val paper = Color(0xFFFBF5E9)
    val card = Color(0xFFFFFDF8)
    val blue = Color(0xFF2B5F8A)
    val deepBlue = Color(0xFF1B3347)
    val pastelBlue = Color(0xFFD6E4EE)
    val amber = Color(0xFF7A5400)
    val deepAmber = Color(0xFF3D2B05)
    val pastelAmber = Color(0xFFFBE2B4)
    val red = Color(0xFFA8322A)
    val deepRed = Color(0xFF4A1410)
    val pastelRed = Color(0xFFF8D8D0)
}
