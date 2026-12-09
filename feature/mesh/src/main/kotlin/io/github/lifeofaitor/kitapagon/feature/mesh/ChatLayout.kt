package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp

/**
 * The message being written always whole at the bottom, the messages above it with at least
 * [MESSAGES_MINIMUM_HEIGHT], and the header on top with the rest, up to its full height. Sideways, with large text or
 * with the keyboard open, the header gives way first: it scrolls on its own instead of hiding the messages.
 */
@Composable
internal fun ChatLayout(
    header: @Composable () -> Unit,
    messages: @Composable () -> Unit,
    composer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(header, messages, composer), modifier = modifier) { slots, constraints ->
        val (headerSlot, messagesSlot, composerSlot) = slots
        val anyHeight = constraints.copy(minHeight = 0)
        val composerPlaceable = composerSlot.single().measure(anyHeight)
        val aboveTheComposer = (constraints.maxHeight - composerPlaceable.height).coerceAtLeast(0)
        val roomForTheHeader = (aboveTheComposer - MESSAGES_MINIMUM_HEIGHT.roundToPx()).coerceAtLeast(0)
        val headerPlaceable = headerSlot.single().measure(anyHeight.copy(maxHeight = roomForTheHeader))
        val messagesHeight = aboveTheComposer - headerPlaceable.height
        val messagesPlaceable =
            messagesSlot.single().measure(constraints.copy(minHeight = messagesHeight, maxHeight = messagesHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            headerPlaceable.placeRelative(0, 0)
            messagesPlaceable.placeRelative(0, headerPlaceable.height)
            composerPlaceable.placeRelative(0, headerPlaceable.height + messagesHeight)
        }
    }
}

// Room for the newest message with the largest text of Android 10, and the space around it.
private val MESSAGES_MINIMUM_HEIGHT = 128.dp
