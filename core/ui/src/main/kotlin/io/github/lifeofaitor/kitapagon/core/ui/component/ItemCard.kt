package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.lifeofaitor.kitapagon.core.ui.theme.Borders
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/**
 * A block that keeps together what belongs to one thing, such as a municipality with its data and its buttons, in
 * place of lines between them. With a [scrollState] it scrolls when it does not fit.
 */
@Composable
fun ItemCard(
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        border = Borders.card(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = (scrollState?.let { Modifier.verticalScroll(it) } ?: Modifier).padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            content = content,
        )
    }
}
