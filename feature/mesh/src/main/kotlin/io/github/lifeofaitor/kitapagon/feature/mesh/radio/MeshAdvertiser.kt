package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseSettings
import android.os.Handler
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioMode

/** The two calls to Android that advertising needs, apart so the advertiser can be tested without a radio. */
internal interface AdvertisingCalls {
    /** Asks Android to start; false when this phone cannot advertise at all. */
    fun start(
        mode: RadioMode,
        callback: AdvertiseCallback,
    ): Boolean

    fun stop(callback: AdvertiseCallback)
}

/** The real calls: the BitChat advertisement with the identifier of the phone in the scan response. */
internal class SystemAdvertisingCalls(
    private val adapter: BluetoothAdapter,
    private val peerId: PeerId,
) : AdvertisingCalls {
    override fun start(
        mode: RadioMode,
        callback: AdvertiseCallback,
    ): Boolean {
        val advertiser = adapter.bluetoothLeAdvertiser
        if (advertiser == null || !adapter.isMultipleAdvertisementSupported) return false
        return try {
            advertiser.startAdvertising(
                MeshGattProfile.advertiseSettings(mode),
                MeshGattProfile.advertiseData(),
                MeshGattProfile.scanResponse(peerId),
                callback,
            )
            true
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }
    }

    override fun stop(callback: AdvertiseCallback) {
        try {
            adapter.bluetoothLeAdvertiser?.stopAdvertising(callback)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            // Without the permission Android has already stopped advertising.
        }
    }
}

/**
 * Makes this phone visible to the searches of other phones, with one advertisement at a time. Android cannot
 * cancel an advertisement that is still starting, so a change of mode waits until it started, and one stopped
 * meanwhile is stopped as soon as it starts, even after the radio thread is gone. A start that fails for a
 * passing reason is retried later and later, up to every 30 seconds, as BitChat does. A phone that cannot
 * advertise still finds others and connects to them, but they cannot find it, so [onFailingChanged] says when
 * it stops and starts being visible: at once for a failure that will not pass, and from the second failure in a
 * row for a passing one, because a single failure usually passes with the retry 5 seconds later.
 */
internal class MeshAdvertiser(
    private val calls: AdvertisingCalls,
    private val handler: Handler,
    private val onFailingChanged: (isFailing: Boolean) -> Unit,
) {
    private var wanted: RadioMode? = null
    private var current: Advertisement? = null
    private var isStarting = false
    private var failures = 0
    private var isFailing = false
    private val retry = Runnable { reconcile() }

    fun start(mode: RadioMode) {
        wanted = mode
        reconcile()
    }

    /** Stops for good: a retry that was waiting does not start it again. */
    fun close() {
        wanted = null
        handler.removeCallbacks(retry)
        current?.cancel()
        current = null
        isStarting = false
    }

    private fun reconcile() {
        val running = current
        if (isStarting || running?.mode == wanted) return
        running?.cancel()
        current = null
        wanted?.let(::startNow)
    }

    private fun startNow(mode: RadioMode) {
        val advertisement = Advertisement(mode)
        if (calls.start(mode, advertisement)) {
            current = advertisement
            isStarting = true
        } else {
            reportFailing(true)
        }
    }

    private fun onStarted(advertisement: Advertisement) {
        if (advertisement !== current) return
        isStarting = false
        failures = 0
        reportFailing(false)
        reconcile()
    }

    private fun onFailed(
        advertisement: Advertisement,
        errorCode: Int,
    ) {
        if (advertisement !== current) return
        isStarting = false
        current = null
        when (errorCode) {
            // That advertisement is already running, so the phone is visible and there is nothing to start.
            AdvertiseCallback.ADVERTISE_FAILED_ALREADY_STARTED -> {
                wanted = null
            }

            in PERMANENT_FAILURES -> {
                wanted = null
                reportFailing(true)
            }

            else -> {
                retryLater()
            }
        }
    }

    private fun retryLater() {
        failures++
        if (failures >= FAILURES_BEFORE_REPORTING) reportFailing(true)
        handler.postDelayed(retry, minOf(RETRY_STEP_MILLIS * failures, MAX_RETRY_MILLIS))
    }

    private fun reportFailing(failing: Boolean) {
        if (failing == isFailing) return
        isFailing = failing
        onFailingChanged(failing)
    }

    private inner class Advertisement(
        val mode: RadioMode,
    ) : AdvertiseCallback() {
        @Volatile private var isCancelled = false

        fun cancel() {
            isCancelled = true
            calls.stop(this)
        }

        // Android answers on the main thread; an advertisement cancelled while starting is stopped right here.
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            if (isCancelled) calls.stop(this) else handler.post { onStarted(this) }
        }

        override fun onStartFailure(errorCode: Int) {
            if (!isCancelled) handler.post { onFailed(this, errorCode) }
        }
    }

    private companion object {
        const val RETRY_STEP_MILLIS = 5_000L
        const val MAX_RETRY_MILLIS = 30_000L
        const val FAILURES_BEFORE_REPORTING = 2
        val PERMANENT_FAILURES =
            setOf(
                AdvertiseCallback.ADVERTISE_FAILED_DATA_TOO_LARGE,
                AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED,
            )
    }
}
