package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

// The content of a screen goes in a centred panel (decision 0030): upright it takes the whole width, and sideways or on
// a tablet its lines do not grow until they are hard to read.
private val PANEL_WIDTH = 600.dp

/** Puts what it holds in the panel. It goes after the scroll, so the margins of the panel scroll it too. */
fun Modifier.centredPanel(): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = PANEL_WIDTH).fillMaxWidth()

/** A whole screen that scrolls, for a few pieces. */
@Composable
fun PanelColumn(
    modifier: Modifier = Modifier,
    padding: Dp = Spacing.medium,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .centredPanel()
                .padding(padding),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        content = content,
    )
}

/** A list in the panel that only builds what is in sight, for many pieces. */
@Composable
fun PanelList(
    modifier: Modifier = Modifier,
    padding: Dp = Spacing.medium,
    spacing: Dp = 0.dp,
    content: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val margin = ((maxWidth - PANEL_WIDTH) / 2).coerceAtLeast(0.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = margin + padding, vertical = padding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}
