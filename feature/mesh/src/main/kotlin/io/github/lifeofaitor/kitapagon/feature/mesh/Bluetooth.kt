package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** What the mesh screen knows about Bluetooth. */
data class BluetoothState(
    /** False on a phone without Bluetooth Low Energy, which cannot use the mesh at all. */
    val isAvailable: Boolean,
    val isOn: Boolean,
    /** The person refused to turn it on when the mesh asked. */
    val wasTurnOnRefused: Boolean = false,
    /** The mesh asked to turn it on, so it may suggest turning it off again when it stops. */
    val wasTurnedOnForTheMesh: Boolean = false,
)

/** Bluetooth as the mesh screen uses it: its state and the two ways of asking the system to turn it on. */
internal class MeshBluetooth(
    val state: BluetoothState,
    /** Turns the mesh on at once if Bluetooth is on; otherwise asks for Bluetooth first and only then. */
    val turnOnTheMesh: () -> Unit,
    /** Asks for Bluetooth again while the mesh is on, after the person switched it off. */
    val askToTurnOn: () -> Unit,
)

/**
 * Keeps the Bluetooth state of the mesh screen. The app never switches Bluetooth off: it may be in use by
 * headphones or a watch, so when the mesh turned it on, the screen only suggests turning it off.
 */
@Composable
internal fun rememberMeshBluetooth(
    session: MeshSession,
    onTurnOnTheMesh: () -> Unit,
): MeshBluetooth {
    val context = LocalContext.current
    val isAvailable = remember { hasBluetoothLowEnergy(context) }
    val isOn by rememberBluetoothOn()
    val wasTurnedOnForTheMesh by session.wasBluetoothTurnedOnForTheMesh.collectAsStateWithLifecycle()
    var wasTurnOnRefused by rememberSaveable { mutableStateOf(false) }
    var turnsOnTheMeshAfterwards by rememberSaveable { mutableStateOf(false) }
    val currentOnTurnOnTheMesh by rememberUpdatedState(onTurnOnTheMesh)
    LaunchedEffect(isOn) { if (isOn) wasTurnOnRefused = false else session.noteBluetoothOff() }
    val askToTurnOn =
        rememberBluetoothTurnOnRequest { turnedOn ->
            wasTurnOnRefused = !turnedOn
            if (turnedOn) session.noteBluetoothTurnedOnForTheMesh()
            if (turnedOn && turnsOnTheMeshAfterwards) currentOnTurnOnTheMesh()
            turnsOnTheMeshAfterwards = false
        }
    return MeshBluetooth(
        state = BluetoothState(isAvailable, isOn, wasTurnOnRefused, wasTurnedOnForTheMesh),
        turnOnTheMesh = {
            turnsOnTheMeshAfterwards = !isBluetoothOn(context)
            if (turnsOnTheMeshAfterwards) askToTurnOn() else currentOnTurnOnTheMesh()
        },
        askToTurnOn = askToTurnOn,
    )
}

internal fun isBluetoothOn(context: Context): Boolean =
    context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true

private fun hasBluetoothLowEnergy(context: Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

@Composable
private fun rememberBluetoothOn(): State<Boolean> =
    rememberSystemSwitch(BluetoothAdapter.ACTION_STATE_CHANGED, ::isBluetoothOn)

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

/** Opens the Bluetooth settings, or the general ones on a phone that does not have a separate screen for it. */
internal fun openBluetoothSettings(context: Context) = openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS)
