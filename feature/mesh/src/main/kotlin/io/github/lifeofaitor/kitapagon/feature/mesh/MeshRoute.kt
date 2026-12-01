package io.github.lifeofaitor.kitapagon.feature.mesh

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The mesh screen joined to the session, the permissions and the service. Turning on asks for the permissions
 * the Android version needs; the session and the service only start once the required ones are granted.
 */
@Composable
fun MeshRoute(
    session: MeshSession,
    isDialerUnavailable: Boolean,
    onCallEmergencyNumber: () -> Unit,
) {
    val context = LocalContext.current
    val status by session.status.collectAsStateWithLifecycle()
    val suggestionNumber = rememberSaveable { MeshNicknames.suggestionNumber() }
    val suggestion = stringResource(R.string.mesh_nickname_suggestion, suggestionNumber)
    var nickname by rememberSaveable { mutableStateOf(suggestion) }
    var wasPermissionDenied by rememberSaveable { mutableStateOf(false) }
    val sdkInt = Build.VERSION.SDK_INT
    val askForPermissions =
        rememberPermissionRequest(sdkInt) { granted ->
            wasPermissionDenied = !granted
            if (granted) turnOn(context, session, nickname)
        }
    MeshScreen(
        state = MeshScreenState(status, nickname, hasBluetoothLowEnergy(context), wasPermissionDenied, sdkInt),
        actions =
            MeshScreenActions(
                onNicknameChange = { nickname = it },
                onTurnOn = askForPermissions,
                onTurnOff = {
                    session.turnOff()
                    MeshService.stop(context)
                },
                onCallEmergencyNumber = onCallEmergencyNumber,
            ),
        isDialerUnavailable = isDialerUnavailable,
    )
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

private fun hasBluetoothLowEnergy(context: Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
