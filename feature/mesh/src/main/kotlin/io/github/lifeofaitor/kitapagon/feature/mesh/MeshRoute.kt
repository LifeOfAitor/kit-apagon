package io.github.lifeofaitor.kitapagon.feature.mesh

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The mesh screen joined to the session, the permissions, Bluetooth and the service. Turning on asks for the
 * permissions the Android version needs and then, if Bluetooth is off, for Bluetooth; the session and the service
 * only start once both are granted.
 */
@Composable
fun MeshRoute(
    session: MeshSession,
    isDialerUnavailable: Boolean,
    onCallEmergencyNumber: () -> Unit,
) {
    val context = LocalContext.current
    val status by session.status.collectAsStateWithLifecycle()
    var nickname by rememberNickname()
    var wasPermissionDenied by rememberSaveable { mutableStateOf(false) }
    val bluetooth = rememberMeshBluetooth(session) { turnOn(context, session, nickname) }
    val sdkInt = Build.VERSION.SDK_INT
    val askForPermissions =
        rememberPermissionRequest(sdkInt) { granted ->
            wasPermissionDenied = !granted
            if (granted) bluetooth.turnOnTheMesh()
        }
    MeshScreen(
        state = MeshScreenState(status, nickname, bluetooth.state, wasPermissionDenied, sdkInt),
        actions =
            MeshScreenActions(
                onNicknameChange = { nickname = it },
                onTurnOn = askForPermissions,
                onTurnOff = {
                    session.turnOff()
                    MeshService.stop(context)
                },
                onTurnBluetoothOn = bluetooth.askToTurnOn,
                onOpenBluetoothSettings = { openBluetoothSettings(context) },
                onCallEmergencyNumber = onCallEmergencyNumber,
            ),
        isDialerUnavailable = isDialerUnavailable,
    )
}

/** The nickname being written, which starts as a suggestion with a different number each time. */
@Composable
private fun rememberNickname(): MutableState<String> {
    val suggestionNumber = rememberSaveable { MeshNicknames.suggestionNumber() }
    val suggestion = stringResource(R.string.mesh_nickname_suggestion, suggestionNumber)
    return rememberSaveable { mutableStateOf(suggestion) }
}

/** Asks for every permission the mesh uses and answers whether the required ones are granted. */
@Composable
private fun rememberPermissionRequest(
    sdkInt: Int,
    onAnswer: (requiredGranted: Boolean) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val requested = (MeshPermissions.required(sdkInt) + MeshPermissions.optional(sdkInt)).toTypedArray()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            onAnswer(MeshPermissions.required(sdkInt).all { results[it] == true || isGranted(context, it) })
        }
    return { launcher.launch(requested) }
}

private fun turnOn(
    context: Context,
    session: MeshSession,
    nickname: String,
) {
    session.turnOn(nickname)
    MeshService.start(context)
}

private fun isGranted(
    context: Context,
    permission: String,
): Boolean = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
