package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/** A short text in a small block of its colour, read before the rest of the screen. */
@Composable
fun Notice(
    text: String,
    kind: NoticeKind,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (kind == NoticeKind.EMERGENCY) colors.errorContainer else colors.tertiaryContainer,
        contentColor = if (kind == NoticeKind.EMERGENCY) colors.onErrorContainer else colors.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Spacing.medium))
    }
}
