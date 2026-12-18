package io.github.lifeofaitor.kitapagon.feature.mesh

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.PrimaryButton
import io.github.lifeofaitor.kitapagon.core.ui.component.SecondaryButton
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

// The chat turned off: what to know before turning it on, the nickname and what is missing to do it.
@Composable
internal fun MeshOff(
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
    if (state.turnOnProgress == TurnOnProgress.PERMISSION_DENIED) PermissionDenied(actions.settings.onOpenApp)
    BluetoothBeforeTurningOn(state, actions.bluetooth.onOpenSettings)
    if (state.radioLimits.isLocationOff) {
        LocationOff(R.string.mesh_location_off_before, actions.settings.onOpenLocation)
    }
    PrimaryButton(
        stringResource(R.string.mesh_turn_on),
        actions.onTurnOn,
        Modifier.fillMaxWidth(),
        enabled = isNicknameValid,
    )
}

// After two refusals Android no longer asks, so the permission can only be given in the settings of the app.
@Composable
private fun PermissionDenied(onOpenAppSettings: () -> Unit) {
    Text(stringResource(R.string.mesh_permission_denied), color = MaterialTheme.colorScheme.error)
    SecondaryButton(stringResource(R.string.mesh_open_app_settings), onOpenAppSettings, Modifier.fillMaxWidth())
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
            SecondaryButton(
                stringResource(R.string.mesh_open_bluetooth_settings),
                onOpenBluetoothSettings,
                Modifier.fillMaxWidth(),
            )
        }
    }
}
