package io.github.lifeofaitor.kitapagon.feature.mesh

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import io.github.lifeofaitor.kitapagon.core.mesh.LowBatteryTurnOff
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import io.github.lifeofaitor.kitapagon.feature.mesh.radio.MeshRadio
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Runs the radio of the session while the service lives and Bluetooth is on: it starts it when Bluetooth comes
 * on, stops it when Bluetooth goes off and tells it when the battery, the charger, the open app or, up to
 * Android 11, the location change. When the battery drops too low without a charger, it turns the mesh off once.
 */
internal class RadioSupervisor(
    private val context: Context,
    private val session: MeshSession,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var radio: MeshRadio? = null
    private var batteryPercent = FULL_BATTERY
    private var isCharging = false
    private val lowBatteryTurnOff = LowBatteryTurnOff()

    private val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                receiverContext: Context,
                intent: Intent,
            ) {
                when (intent.action) {
                    Intent.ACTION_BATTERY_CHANGED -> onBattery(intent)
                    BluetoothAdapter.ACTION_STATE_CHANGED -> onBluetoothChanged()
                    LocationManager.MODE_CHANGED_ACTION -> onLocationChanged()
                }
            }
        }

    fun start() {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        if (MeshPermissions.asksForLocation(
                Build.VERSION.SDK_INT,
            )
        ) {
            filter.addAction(LocationManager.MODE_CHANGED_ACTION)
        }
        // Exported because only the system sends these protected broadcasts (see rememberBluetoothOn). The
        // battery comes back at once, so the radio starts with the right profile instead of changing it later.
        val battery = ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        battery?.let(::readBattery)
        if (turnsOffForLowBattery()) return
        scope.launch { session.isAppOpen.drop(1).collect { radio?.update(conditions()) } }
        scope.launch { session.messagesToSend.collect { radio?.sendPublicMessage(it) } }
        startRadio()
    }

    fun stop() {
        context.unregisterReceiver(receiver)
        scope.cancel()
        stopRadio(sayGoodbye = true)
    }

    private fun onBattery(intent: Intent) {
        readBattery(intent)
        if (!turnsOffForLowBattery()) radio?.update(conditions())
    }

    // The service stops the radio when it is destroyed, as when the person turns the mesh off.
    private fun turnsOffForLowBattery(): Boolean {
        val dropped = lowBatteryTurnOff.shouldTurnOff(batteryPercent, isCharging)
        if (!dropped || session.status.value !is MeshStatus.On) {
            return false
        }
        session.turnOffForLowBattery()
        MeshService.stop(context)
        return true
    }

    private fun readBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) batteryPercent = level * FULL_BATTERY / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    }

    // Nothing can be said goodbye to once Bluetooth is going off.
    private fun onBluetoothChanged() {
        if (isBluetoothOn(context)) startRadio() else stopRadio(sayGoodbye = false)
    }

    private fun onLocationChanged() {
        radio?.setLocationOn(isLocationOn(context))
    }

    private fun startRadio() {
        val on = session.status.value as? MeshStatus.On
        if (radio == null && on != null && isBluetoothOn(context)) {
            radio =
                MeshRadio(context, on.identity, session.radioListener, isLocationOn(context))
                    .also { it.start(conditions()) }
        }
    }

    private fun stopRadio(sayGoodbye: Boolean) {
        radio?.stop(sayGoodbye)
        radio = null
    }

    private fun conditions() =
        RadioConditions(batteryPercent, isCharging, session.isAppOpen.value, hasDirectLinks = false)

    private companion object {
        const val FULL_BATTERY = 100
    }
}
