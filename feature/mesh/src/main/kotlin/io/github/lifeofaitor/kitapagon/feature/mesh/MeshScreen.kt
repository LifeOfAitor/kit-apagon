package io.github.lifeofaitor.kitapagon.feature.mesh

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.mesh.LowBatteryTurnOff
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberReminder
import io.github.lifeofaitor.kitapagon.core.ui.component.Notice
import io.github.lifeofaitor.kitapagon.core.ui.component.NoticeKind
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** What the screen shows: the mesh off with the nickname being written, or on with its chat. */
data class MeshScreenState(
    val status: MeshStatus,
    val nickname: String,
    val bluetooth: BluetoothState,
    val turnOnProgress: TurnOnProgress,
    val chat: MeshChatState = MeshChatState(),
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val radioLimits: RadioLimits = RadioLimits(),
)

/** What keeps this phone from finding the others, or the others from finding it, while Bluetooth is on. */
data class RadioLimits(
    /** Up to Android 11 the search finds no phone with the location switched off; only others can find this one. */
    val isLocationOff: Boolean = false,
    /** This phone keeps failing to advertise while on: it finds others, but they cannot find it. */
    val isAdvertisingFailing: Boolean = false,
)

/** What the screen shows, decided once from its state. */
private sealed interface MeshScreenMode {
    /** A phone without Bluetooth Low Energy, which cannot use the mesh at all. */
    data object Unavailable : MeshScreenMode

    data object Off : MeshScreenMode

    data class Chat(
        val on: MeshStatus.On,
    ) : MeshScreenMode
}

private val MeshScreenState.mode: MeshScreenMode
    get() =
        when {
            !bluetooth.isAvailable -> MeshScreenMode.Unavailable
            status is MeshStatus.On -> MeshScreenMode.Chat(status)
            else -> MeshScreenMode.Off
        }

/** What the person can do on the screen. */
class MeshScreenActions(
    val onNicknameChange: (String) -> Unit,
    val onTurnOn: () -> Unit,
    val onTurnOff: () -> Unit,
    val bluetooth: BluetoothActions,
    val settings: SettingsActions,
    val chat: MeshChatActions,
)

/** The screens of the system settings that the mesh screen opens; those of Bluetooth go with the rest of Bluetooth. */
class SettingsActions(
    val onOpenLocation: () -> Unit,
    val onOpenApp: () -> Unit,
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
    val mode = state.mode
    val keyboardCloser = remember { FocusRequester() }
    Surface(modifier = modifier.fillMaxSize()) {
        val screenModifier =
            Modifier
                .safeDrawingPadding()
                .closesTheKeyboardOnTap(keyboardCloser)
                .padding(horizontal = Spacing.large)
        if (mode is MeshScreenMode.Chat) {
            ChatLayout(
                header = { ChatHeader(state, mode.on, actions) },
                messages = { ScrollingPart(state, mode, actions) },
                composer = {
                    MessageComposer(
                        draft = state.chat.draft,
                        actions = actions.chat,
                        canSend = state.bluetooth.isOn,
                        modifier = Modifier.padding(bottom = Spacing.medium),
                    )
                },
                modifier = screenModifier,
            )
        } else {
            ScrollingPart(state, mode, actions, screenModifier)
        }
    }
}

/**
 * What stays at the top of an open chat, however long it gets: the 112 reminder (decision 0024), the button to
 * turn the mesh off and what is missing for the mesh to work fully. It is kept short, because with the keyboard
 * open a small phone has little room left.
 */
@Composable
private fun ChatHeader(
    state: MeshScreenState,
    status: MeshStatus.On,
    actions: MeshScreenActions,
) {
    Column(
        modifier =
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = Spacing.large, bottom = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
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
        ProblemsWhileOn(state, actions)
    }
}

// Without Bluetooth nothing is sent, so it is asked for again. Without the location, up to Android 11, this phone
// still receives from the phones that find it, so only the settings are offered; when it cannot advertise, it still
// finds the others, and there is nothing the person can do about it.
@Composable
private fun ProblemsWhileOn(
    state: MeshScreenState,
    actions: MeshScreenActions,
) {
    if (!state.bluetooth.isOn) {
        Text(stringResource(R.string.mesh_bluetooth_off_while_on), color = MaterialTheme.colorScheme.error)
        Button(
            onClick = actions.bluetooth.onTurnOn,
            modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
        ) { Text(stringResource(R.string.mesh_turn_bluetooth_on)) }
        return
    }
    if (state.radioLimits.isLocationOff) {
        LocationOff(R.string.mesh_location_off_while_on, actions.settings.onOpenLocation)
    }
    if (state.radioLimits.isAdvertisingFailing) {
        Text(stringResource(R.string.mesh_advertising_failing), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun LocationOff(
    @StringRes explanation: Int,
    onOpenLocationSettings: () -> Unit,
) {
    Text(stringResource(explanation), color = MaterialTheme.colorScheme.error)
    Button(
        onClick = onOpenLocationSettings,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
    ) { Text(stringResource(R.string.mesh_open_location_settings)) }
}

// A tap outside the message being written closes the keyboard, as in any chat. Buttons, the text field and
// scrolling keep their own touches, so only a tap on empty space or on a message gets here. The tap gives the focus
// to the screen instead of clearing it: on Android 8 a cleared focus comes back to the first text field, which would
// open the keyboard again. A focus target has no semantics, so TalkBack does not stop on the screen.
private fun Modifier.closesTheKeyboardOnTap(screenFocus: FocusRequester): Modifier =
    focusRequester(screenFocus)
        .focusTarget()
        .pointerInput(screenFocus) { detectTapGestures { screenFocus.requestFocus() } }

// With the chat open the newest messages are at the bottom, next to the message being written.
@Composable
private fun ScrollingPart(
    state: MeshScreenState,
    mode: MeshScreenMode,
    actions: MeshScreenActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState(), reverseScrolling = mode is MeshScreenMode.Chat)
                .padding(vertical = Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) { MeshScreenBody(state, mode, actions) }
}

// The open chat keeps its title and the 112 reminder in the header, above the messages.
@Composable
private fun MeshScreenBody(
    state: MeshScreenState,
    mode: MeshScreenMode,
    actions: MeshScreenActions,
) {
    if (mode !is MeshScreenMode.Chat) {
        SectionTitle(stringResource(R.string.mesh_title))
        EmergencyNumberReminder()
    }
    Text(stringResource(R.string.mesh_explanation))
    val whyOff =
        when ((state.status as? MeshStatus.Off)?.reason) {
            OffReason.CLOSED_WITH_THE_APP -> stringResource(R.string.mesh_closed_with_the_app)
            OffReason.LOW_BATTERY -> stringResource(R.string.mesh_turned_off_for_low_battery, LowBatteryTurnOff.PERCENT)
            null -> null
        }
    whyOff?.let { Notice(it, NoticeKind.WARNING) }
    when (mode) {
        MeshScreenMode.Unavailable -> Text(stringResource(R.string.mesh_bluetooth_unavailable))
        is MeshScreenMode.Chat -> MeshChat(mode.on, state.chat, isBluetoothOn = state.bluetooth.isOn)
        MeshScreenMode.Off -> MeshOff(state, actions)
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
    // After two refusals Android no longer asks, so the permission can only be given in the settings of the app.
    if (state.turnOnProgress == TurnOnProgress.PERMISSION_DENIED) {
        Text(stringResource(R.string.mesh_permission_denied), color = MaterialTheme.colorScheme.error)
        OutlinedButton(
            onClick = actions.settings.onOpenApp,
            modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
        ) { Text(stringResource(R.string.mesh_open_app_settings)) }
    }
    BluetoothBeforeTurningOn(state, actions.bluetooth.onOpenSettings)
    if (state.radioLimits.isLocationOff) {
        LocationOff(R.string.mesh_location_off_before, actions.settings.onOpenLocation)
    }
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
    state: MeshScreenState,
    onOpenBluetoothSettings: () -> Unit,
) {
    val bluetooth = state.bluetooth
    when {
        !bluetooth.isOn && state.turnOnProgress == TurnOnProgress.BLUETOOTH_REFUSED -> {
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
