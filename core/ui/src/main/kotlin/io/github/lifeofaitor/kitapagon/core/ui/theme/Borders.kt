package io.github.lifeofaitor.kitapagon.core.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Blocks stand out by a thin line instead of a shadow (decision 0030), which is also cheaper to draw. */
object Borders {
    private val width = 1.dp

    /** Around a card, in a quiet colour. */
    @Composable
    fun card(): BorderStroke = of(MaterialTheme.colorScheme.outlineVariant)

    /** Around what is touched, in a colour that is seen without looking for it. */
    @Composable
    fun control(): BorderStroke = of(MaterialTheme.colorScheme.outline)

    fun of(color: Color): BorderStroke = BorderStroke(width, color)
}
