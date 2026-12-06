package io.github.lifeofaitor.kitapagon.feature.mesh

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberReminder
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** What the screen shows: the mesh off with the nickname being written, or on with its chat. */
data class MeshScreenState(
    val status: MeshStatus,
    val nickname: String,
    val bluetooth: BluetoothState,
    val wasPermissionDenied: Boolean,
    val chat: MeshChatState = MeshChatState(),
    val sdkInt: Int = Build.VERSION.SDK_INT,
)

/** What the person can do on the screen. */
class MeshScreenActions(
    val onNicknameChange: (String) -> Unit,
    val onTurnOn: () -> Unit,
    val onTurnOff: () -> Unit,
    val bluetooth: BluetoothActions,
    val chat: MeshChatActions,
)

/** What the person can do about Bluetooth from the screen; the app never switches it off by itself. */
class BluetoothActions(
    val onTurnOn: () -> Unit,
    val onOpenSettings: () -> Unit,
)

/**
 * The public chat of the mesh. Before it is turned on, the screen says everything the person should know: the
 * messages are public, anyone can choose any nickname, it uses battery and, up to Android 11, Android asks for the
 * location although the app never reads it (decision 0020).
 */
@Composable
fun MeshScreen(
    state: MeshScreenState,
    actions: MeshScreenActions,
    modifier: Modifier = Modifier,
) {
    val isChatOpen = state.bluetooth.isAvailable && state.status is MeshStatus.On
    Surface(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.safeDrawingPadding().padding(horizontal = Spacing.large)) {
            if (state.status is MeshStatus.On && isChatOpen) {
                ChatHeader(
                    status = state.status,
                    isBluetoothOn = state.bluetooth.isOn,
                    actions = actions,
                    modifier = Modifier.padding(top = Spacing.large, bottom = Spacing.small),
                )
            }
            ScrollingPart(state, actions, isChatOpen, Modifier.weight(1f))
            if (isChatOpen) {
                MessageComposer(
                    draft = state.chat.draft,
                    actions = actions.chat,
                    canSend = state.bluetooth.isOn,
                    modifier = Modifier.padding(bottom = Spacing.medium),
                )
            }
        }
    }
}

/**
 * What stays at the top of an open chat, however long it gets: the 112 reminder (decision 0024), the button to
 * turn the mesh off and, if Bluetooth went off, the way to turn it on again, without which nothing is sent. It is
 * kept short, because with the keyboard open a small phone has little room left.
 */
@Composable
private fun ChatHeader(
    status: MeshStatus.On,
    isBluetoothOn: Boolean,
    actions: MeshScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle(stringResource(R.string.mesh_title))
                Text(stringResource(R.string.mesh_on, status.nickname), style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(onClick = actions.onTurnOff, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
                Text(stringResource(R.string.mesh_turn_off))
            }
        }
        EmergencyNumberReminder()
        if (!isBluetoothOn) {
            Text(stringResource(R.string.mesh_bluetooth_off_while_on), color = MaterialTheme.colorScheme.error)
            Button(
                onClick = actions.bluetooth.onTurnOn,
                modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
            ) { Text(stringResource(R.string.mesh_turn_bluetooth_on)) }
        }
    }
}

// With the chat open the newest messages are at the bottom, next to the message being written.
@Composable
private fun ScrollingPart(
    state: MeshScreenState,
    actions: MeshScreenActions,
    isChatOpen: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState(), reverseScrolling = isChatOpen)
                .padding(vertical = Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) { MeshScreenBody(state, actions) }
}

@Composable
private fun MeshScreenBody(
    state: MeshScreenState,
    actions: MeshScreenActions,
) {
    val isChatOpen = state.bluetooth.isAvailable && state.status is MeshStatus.On
    if (!isChatOpen) {
        SectionTitle(stringResource(R.string.mesh_title))
        EmergencyNumberReminder()
    }
    Text(stringResource(R.string.mesh_explanation))
    when {
        !state.bluetooth.isAvailable -> Text(stringResource(R.string.mesh_bluetooth_unavailable))
        state.status is MeshStatus.On -> MeshChat(state.status, state.chat, isBluetoothOn = state.bluetooth.isOn)
        else -> MeshOff(state, actions)
    }
}

@Composable
private fun MeshOff(
    state: MeshScreenState,
    actions: MeshScreenActions,
) {
    Warnings(state.sdkInt)
    val isNicknameValid = MeshNicknames.isValid(state.nickname)
    OutlinedTextField(
        value = state.nickname,
        onValueChange = actions.onNicknameChange,
        label = { Text(stringResource(R.string.mesh_nickname_label)) },
        supportingText = { if (!isNicknameValid) Text(stringResource(R.string.mesh_nickname_invalid)) },
        isError = !isNicknameValid,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.wasPermissionDenied) {
        Text(stringResource(R.string.mesh_permission_denied), color = MaterialTheme.colorScheme.error)
    }
    BluetoothBeforeTurningOn(state.bluetooth, actions.bluetooth.onOpenSettings)
    Button(
        onClick = actions.onTurnOn,
        enabled = isNicknameValid,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
    ) { Text(stringResource(R.string.mesh_turn_on)) }
}

@Composable
private fun Warnings(sdkInt: Int) {
    Text(stringResource(R.string.mesh_before_turning_on), style = MaterialTheme.typography.titleMedium)
    val warnings =
        listOfNotNull(
            R.string.mesh_warning_public,
            R.string.mesh_warning_nicknames,
            R.string.mesh_warning_battery,
            R.string.mesh_warning_identity,
            R.string.mesh_warning_location.takeIf { MeshPermissions.asksForLocation(sdkInt) },
            R.string.mesh_warning_open_app.takeIf { MeshPermissions.searchesOnlyWithTheAppOpen(sdkInt) },
        )
    warnings.forEach { Text("• ${stringResource(it)}", modifier = Modifier.padding(start = Spacing.small)) }
}

// Off, the screen says Bluetooth will be asked for, that it was refused, or that the mesh turned it on and it can be
// switched off again: the app never switches it off itself, because the person may use it for something else.
@Composable
private fun BluetoothBeforeTurningOn(
    bluetooth: BluetoothState,
    onOpenBluetoothSettings: () -> Unit,
) {
    when {
        !bluetooth.isOn && bluetooth.wasTurnOnRefused -> {
            Text(stringResource(R.string.mesh_bluetooth_refused), color = MaterialTheme.colorScheme.error)
        }

        !bluetooth.isOn -> {
            Text(stringResource(R.string.mesh_bluetooth_off_before))
        }

        bluetooth.wasTurnedOnForTheMesh -> {
            Text(stringResource(R.string.mesh_bluetooth_can_turn_off))
            OutlinedButton(
                onClick = onOpenBluetoothSettings,
                modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
            ) { Text(stringResource(R.string.mesh_open_bluetooth_settings)) }
        }
    }
}
