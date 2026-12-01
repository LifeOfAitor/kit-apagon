package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

/**
 * Whether Bluetooth is on, kept up to date while the screen is shown: it listens to the system and checks again
 * when the screen comes back, because the person may switch it from the quick settings at any moment.
 */
@Composable
private fun rememberBluetoothOn(): State<Boolean> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isOn = remember { mutableStateOf(isBluetoothOn(context)) }
    DisposableEffect(context, lifecycle) {
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    receiverContext: Context,
                    intent: Intent,
                ) {
                    isOn.value = isBluetoothOn(context)
                }
            }
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        // Exported because only the system can send this protected broadcast, and before Android 13 a receiver
        // that is not exported requires a permission the sending system process may not hold. The receiver reads
        // the adapter again instead of trusting the broadcast, so a forged one could change nothing.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) isOn.value = isBluetoothOn(context)
            }
        lifecycle.addObserver(observer)
        onDispose {
            context.unregisterReceiver(receiver)
            lifecycle.removeObserver(observer)
        }
    }
    return isOn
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

/** Opens the Bluetooth settings, or the general ones on a phone that does not have a separate screen for it. */
internal fun openBluetoothSettings(context: Context) {
    try {
        context.startActivity(settingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(settingsIntent(Settings.ACTION_SETTINGS))
    }
}

private fun settingsIntent(action: String): Intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
