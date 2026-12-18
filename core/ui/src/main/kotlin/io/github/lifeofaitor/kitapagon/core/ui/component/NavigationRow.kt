package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.ui.R
import io.github.lifeofaitor.kitapagon.core.ui.theme.Borders
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/**
 * A line that leads to another screen: its title, what is there and an arrow. The buttons, which do something where
 * they are, have their text in the middle and no arrow, so the two are never confused.
 */
@Composable
fun NavigationRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = Borders.card(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = RowSize,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            icon?.let { RowIcon(it) }
            RowTexts(title, summary, Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.icon_chevron_right),
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowIcon(
    @DrawableRes icon: Int,
) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(ICON_SIZE),
    )
}

@Composable
private fun RowTexts(
    title: String,
    summary: String?,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        summary?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val ROW_HEIGHT = 64.dp
private val RowSize = Modifier.heightIn(min = ROW_HEIGHT).padding(horizontal = Spacing.medium, vertical = Spacing.small)
private val ICON_SIZE = 28.dp
