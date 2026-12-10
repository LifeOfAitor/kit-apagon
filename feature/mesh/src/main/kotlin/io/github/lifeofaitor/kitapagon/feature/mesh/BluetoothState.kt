package io.github.lifeofaitor.kitapagon.feature.mesh

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.ui.system.openSettings
import io.github.lifeofaitor.kitapagon.core.ui.system.rememberSystemSwitch

/** What the mesh screen knows about Bluetooth. */
data class BluetoothState(
    /** False on a phone without Bluetooth Low Energy, which cannot use the mesh at all. */
    val isAvailable: Boolean,
    val isOn: Boolean,
    /** The mesh asked to turn it on, so it may suggest turning it off again when it stops. */
    val wasTurnedOnForTheMesh: Boolean = false,
)

/**
 * Keeps the Bluetooth state of the mesh screen. The app never switches Bluetooth off: it may be in use by
 * headphones or a watch, so when the mesh turned it on, the screen only suggests turning it off.
 */
@Composable
internal fun rememberBluetoothState(session: MeshSession): BluetoothState {
    val context = LocalContext.current
    val isAvailable = remember { hasBluetoothLowEnergy(context) }
    val isOn by rememberBluetoothOn()
    val wasTurnedOnForTheMesh by session.wasBluetoothTurnedOnForTheMesh.collectAsStateWithLifecycle()
    LaunchedEffect(isOn) { if (!isOn) session.noteBluetoothOff() }
    return BluetoothState(isAvailable, isOn, wasTurnedOnForTheMesh)
}

internal fun isBluetoothOn(context: Context): Boolean =
    context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true

private fun hasBluetoothLowEnergy(context: Context): Boolean =
    context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

@Composable
private fun rememberBluetoothOn(): State<Boolean> =
    rememberSystemSwitch(BluetoothAdapter.ACTION_STATE_CHANGED, ::isBluetoothOn)

/** Opens the Bluetooth settings, or the general ones on a phone that does not have a separate screen for it. */
internal fun openBluetoothSettings(context: Context) = openSettings(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
