package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.lifeofaitor.kitapagon.core.mesh.PublicChat
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import io.github.lifeofaitor.kitapagon.core.ui.theme.Borders
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import io.github.lifeofaitor.kitapagon.core.ui.R as CoreUiR

/** The chat while the mesh is on: who is near, the messages of this session and the one being written. */
data class MeshChatState(
    val nearbyPhones: List<String> = emptyList(),
    val messages: List<PublicMessage> = emptyList(),
    val draft: String = "",
)

class MeshChatActions(
    val onDraftChange: (String) -> Unit,
    val onSend: () -> Unit,
)

/** A message that BitChat accepts and signs the same way: not empty and short enough to travel uncompressed. */
object MeshMessages {
    fun isValid(text: String): Boolean {
        val bytes = text.trim().toByteArray(Charsets.UTF_8).size
        return bytes in 1..PublicChat.MAX_MESSAGE_BYTES
    }
}

// Without Bluetooth nothing is searched or sent: the screen keeps only the messages that already arrived.
@Composable
internal fun MeshChat(
    status: MeshStatus.On,
    chat: MeshChatState,
    isBluetoothOn: Boolean,
) {
    if (isBluetoothOn) NearbyPhones(chat.nearbyPhones)
    Text(stringResource(R.string.mesh_messages_title), style = MaterialTheme.typography.titleMedium)
    if (chat.messages.isEmpty()) Text(stringResource(R.string.mesh_messages_none))
    chat.messages.forEach { MessageBubble(it, isMine = it.sender == status.identity.peerId) }
}

/**
 * The message being written with its send button on the right, so it can be sent with the keyboard open. The
 * screen keeps it at the bottom, above the keyboard.
 */
@Composable
internal fun MessageComposer(
    draft: String,
    actions: MeshChatActions,
    canSend: Boolean,
    modifier: Modifier = Modifier,
) {
    val isTooLong = draft.trim().toByteArray(Charsets.UTF_8).size > PublicChat.MAX_MESSAGE_BYTES
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = actions.onDraftChange,
                placeholder = { Text(stringResource(R.string.mesh_draft_label)) },
                isError = isTooLong,
                maxLines = MAX_DRAFT_LINES,
                modifier = Modifier.weight(1f),
            )
            SendButton(actions.onSend, enabled = canSend && MeshMessages.isValid(draft))
        }
        Text(
            stringResource(if (isTooLong) R.string.mesh_draft_too_long else R.string.mesh_draft_public),
            style = MaterialTheme.typography.bodySmall,
            color = if (isTooLong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.medium, top = Spacing.small),
        )
    }
}

@Composable
private fun SendButton(
    onSend: () -> Unit,
    enabled: Boolean,
) {
    FilledIconButton(
        onClick = onSend,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.size(TouchTargets.minimum),
    ) { Icon(painterResource(CoreUiR.drawable.icon_send), stringResource(R.string.mesh_send)) }
}

@Composable
private fun NearbyPhones(nicknames: List<String>) {
    val text =
        if (nicknames.isEmpty()) {
            stringResource(R.string.mesh_nearby_none)
        } else {
            pluralStringResource(R.plurals.mesh_nearby, nicknames.size, nicknames.size, nicknames.joinToString(", "))
        }
    Text(text)
}

// This phone's messages go on the right and the others on the left, as in any chat; the side, the colour of the
// bubble and the author's name each tell it, so no single one is needed.
@Composable
private fun MessageBubble(
    message: PublicMessage,
    isMine: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val author = if (isMine) stringResource(R.string.mesh_message_you) else message.nickname
    val authorColor =
        if (isMine) colors.onSecondaryContainer else NicknameColors.of(message.sender, colors.isDarkMode())
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        if (isMine) Spacer(Modifier.weight(SIDE_MARGIN))
        Surface(
            color = if (isMine) colors.secondaryContainer else colors.surfaceContainerHigh,
            shape = MaterialTheme.shapes.medium,
            border = if (isMine) null else Borders.card(),
            modifier = Modifier.weight(BUBBLE_WIDTH, fill = false),
        ) { BubbleTexts(author, authorColor, message) }
        if (!isMine) Spacer(Modifier.weight(SIDE_MARGIN))
    }
}

@Composable
private fun BubbleTexts(
    author: String,
    authorColor: Color,
    message: PublicMessage,
) {
    val time =
        DateTimeFormatter
            .ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(message.timestampMillis))
    Column(modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small)) {
        Text(author, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = authorColor)
        Text(message.text, style = MaterialTheme.typography.bodyLarge)
        Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun ColorScheme.isDarkMode(): Boolean = background.luminance() < HALF

private const val MAX_DRAFT_LINES = 4
private const val BUBBLE_WIDTH = 0.85f
private const val SIDE_MARGIN = 0.15f
private const val HALF = 0.5f
