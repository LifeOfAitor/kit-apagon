package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseSettings
import android.os.Handler
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioMode

/**
 * Makes this phone visible to the searches of other phones. A start that fails for a passing reason is retried
 * later and later, up to every 30 seconds, as BitChat does, so the phone never stays invisible until Bluetooth
 * is switched off and on. A phone that cannot advertise still finds others and connects to them.
 */
internal class MeshAdvertiser(
    private val adapter: BluetoothAdapter,
    private val handler: Handler,
    private val peerId: PeerId,
) {
    private var callback: AdvertiseCallback? = null
    private var mode: RadioMode? = null
    private var failures = 0
    private val retry = Runnable { mode?.let(::start) }

    fun start(mode: RadioMode) {
        stop()
        this.mode = mode
        val advertiser = adapter.bluetoothLeAdvertiser
        if (advertiser != null && adapter.isMultipleAdvertisementSupported) {
            val started = AdvertiseStarted()
            callback = started
            try {
                advertiser.startAdvertising(
                    MeshGattProfile.advertiseSettings(mode),
                    MeshGattProfile.advertiseData(),
                    MeshGattProfile.scanResponse(peerId),
                    started,
                )
            } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                callback = null
            }
        }
    }

    fun stop() {
        handler.removeCallbacks(retry)
        val current = callback ?: return
        callback = null
        try {
            adapter.bluetoothLeAdvertiser?.stopAdvertising(current)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            return
        }
    }

    /** Stops for good: a retry that was waiting does not start it again. */
    fun close() {
        mode = null
        stop()
    }

    private inner class AdvertiseStarted : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            handler.post { failures = 0 }
        }

        override fun onStartFailure(errorCode: Int) {
            handler.post {
                if (callback === this) callback = null
                if (errorCode !in PERMANENT_FAILURES) {
                    failures++
                    handler.postDelayed(retry, minOf(RETRY_STEP_MILLIS * failures, MAX_RETRY_MILLIS))
                }
            }
        }
    }

    private companion object {
        const val RETRY_STEP_MILLIS = 5_000L
        const val MAX_RETRY_MILLIS = 30_000L
        val PERMANENT_FAILURES =
            setOf(
                AdvertiseCallback.ADVERTISE_FAILED_ALREADY_STARTED,
                AdvertiseCallback.ADVERTISE_FAILED_DATA_TOO_LARGE,
                AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED,
            )
    }
}
