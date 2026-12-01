package io.github.lifeofaitor.kitapagon.feature.mesh

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberNotice
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** What the screen shows: the mesh off with the nickname being written, or on. */
data class MeshScreenState(
    val status: MeshStatus,
    val nickname: String,
    val isBluetoothAvailable: Boolean,
    val wasPermissionDenied: Boolean,
    val sdkInt: Int = Build.VERSION.SDK_INT,
)

/** What the person can do on the screen. */
class MeshScreenActions(
    val onNicknameChange: (String) -> Unit,
    val onTurnOn: () -> Unit,
    val onTurnOff: () -> Unit,
    val onCallEmergencyNumber: () -> Unit,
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
    isDialerUnavailable: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            SectionTitle(stringResource(R.string.mesh_title))
            EmergencyNumberNotice(actions.onCallEmergencyNumber, isDialerUnavailable = isDialerUnavailable)
            Text(stringResource(R.string.mesh_explanation))
            when {
                !state.isBluetoothAvailable -> Text(stringResource(R.string.mesh_bluetooth_unavailable))
                state.status is MeshStatus.On -> MeshOn(state.status, actions.onTurnOff)
                else -> MeshOff(state, actions)
            }
        }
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

@Composable
private fun MeshOn(
    status: MeshStatus.On,
    onTurnOff: () -> Unit,
) {
    Text(stringResource(R.string.mesh_on, status.nickname), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.mesh_not_searching_yet))
    OutlinedButton(
        onClick = onTurnOff,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
    ) { Text(stringResource(R.string.mesh_turn_off)) }
}
