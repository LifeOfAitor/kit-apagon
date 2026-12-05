package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.mesh.PublicChat
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
    actions: MeshChatActions,
    isBluetoothOn: Boolean,
) {
    if (isBluetoothOn) NearbyPhones(chat.nearbyPhones)
    Text(stringResource(R.string.mesh_messages_title), style = MaterialTheme.typography.titleMedium)
    if (chat.messages.isEmpty()) Text(stringResource(R.string.mesh_messages_none))
    chat.messages.forEach { MessageLine(it, isMine = it.sender == status.identity.peerId) }
    MessageComposer(chat.draft, actions, isBluetoothOn)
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

@Composable
private fun MessageLine(
    message: PublicMessage,
    isMine: Boolean,
) {
    val time =
        DateTimeFormatter
            .ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(message.timestampMillis))
    val author = if (isMine) stringResource(R.string.mesh_message_mine, message.nickname) else message.nickname
    Text(stringResource(R.string.mesh_message_line, time, author, message.text))
}

@Composable
private fun MessageComposer(
    draft: String,
    actions: MeshChatActions,
    canSend: Boolean,
) {
    val isTooLong = draft.trim().toByteArray(Charsets.UTF_8).size > PublicChat.MAX_MESSAGE_BYTES
    OutlinedTextField(
        value = draft,
        onValueChange = actions.onDraftChange,
        label = { Text(stringResource(R.string.mesh_draft_label)) },
        supportingText = {
            Text(stringResource(if (isTooLong) R.string.mesh_draft_too_long else R.string.mesh_draft_public))
        },
        isError = isTooLong,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = actions.onSend,
        enabled = canSend && MeshMessages.isValid(draft),
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
    ) { Text(stringResource(R.string.mesh_send)) }
}
