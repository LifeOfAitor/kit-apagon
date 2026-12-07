package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Turning the mesh on from the screen, and how it stands. */
internal class MeshTurnOnRequests(
    val progress: TurnOnProgress,
    /** Asks for the permissions, then for Bluetooth if it is off, and starts the mesh once both are granted. */
    val turnOn: () -> Unit,
    /** Asks for Bluetooth again while the mesh is on, after the person switched it off. */
    val askForBluetooth: () -> Unit,
)

/** Asks the system each question in turn and follows [MeshTurnOn]; the progress survives turning the phone. */
@Composable
internal fun rememberMeshTurnOn(
    session: MeshSession,
    sdkInt: Int,
    bluetooth: BluetoothState,
    onStartTheMesh: () -> Unit,
): MeshTurnOnRequests {
    val context = LocalContext.current
    var progress by rememberSaveable { mutableStateOf(TurnOnProgress.IDLE) }
    val currentOnStartTheMesh by rememberUpdatedState(onStartTheMesh)
    LaunchedEffect(bluetooth.isOn) { if (bluetooth.isOn) progress = MeshTurnOn.afterBluetoothCameOn(progress) }
    val askForBluetooth =
        rememberBluetoothTurnOnRequest { turnedOn ->
            if (turnedOn) session.noteBluetoothTurnedOnForTheMesh()
            val outcome = MeshTurnOn.afterBluetoothRequest(progress, turnedOn)
            progress = outcome.progress
            if (outcome.step == TurnOnStep.START_THE_MESH) currentOnStartTheMesh()
        }
    val askForPermissions =
        rememberPermissionRequest(sdkInt) { granted ->
            val outcome = MeshTurnOn.afterPermissions(granted, isBluetoothOn(context))
            progress = outcome.progress
            when (outcome.step) {
                TurnOnStep.ASK_FOR_BLUETOOTH -> askForBluetooth()
                TurnOnStep.START_THE_MESH -> currentOnStartTheMesh()
                TurnOnStep.NOTHING -> Unit
            }
        }
    return MeshTurnOnRequests(progress, askForPermissions, askForBluetooth)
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

/**
 * Asks the system to turn Bluetooth on with its own dialog: since Android 13 an app cannot switch it by itself.
 * If the phone has no such dialog, the answer is whether Bluetooth is on, so the screen says it is needed.
 */
@Composable
private fun rememberBluetoothTurnOnRequest(onAnswer: (isOn: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            onAnswer(result.resultCode == Activity.RESULT_OK || isBluetoothOn(context))
        }
    return {
        try {
            launcher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (_: ActivityNotFoundException) {
            onAnswer(isBluetoothOn(context))
        }
    }
}

private fun isGranted(
    context: Context,
    permission: String,
): Boolean = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
