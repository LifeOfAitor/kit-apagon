package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.os.Handler
import android.os.ParcelUuid
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile

/**
 * Searches for phones that advertise the BitChat service, in the windows of the radio profile. Every window
 * starts a fresh search, which also revives one that Android stopped without saying so; a search that never
 * stops is renewed every 10 minutes, because Android turns searches longer than 30 minutes into passive ones.
 */
internal class MeshScanner(
    private val adapter: BluetoothAdapter,
    private val handler: Handler,
    private val onFound: (FoundPhone, BluetoothDevice) -> Unit,
) {
    private var profile: RadioProfile? = null
    private var isScanning = false
    private val startWindow = Runnable { openWindow() }
    private val endWindow = Runnable { closeWindow() }

    private val callback =
        object : ScanCallback() {
            override fun onScanResult(
                callbackType: Int,
                result: ScanResult,
            ) {
                handler.post { report(result) }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                handler.post { results.forEach(::report) }
            }

            // The next window tries again; until then the phone still accepts connections from others.
            override fun onScanFailed(errorCode: Int) {
                handler.post { isScanning = false }
            }
        }

    fun start(profile: RadioProfile) {
        stop()
        this.profile = profile
        openWindow()
    }

    /** Starts a fresh search at once with the same profile; it does nothing while the scanner is stopped. */
    fun restart() {
        profile?.let(::start)
    }

    fun stop() {
        profile = null
        handler.removeCallbacks(startWindow)
        handler.removeCallbacks(endWindow)
        stopScan()
    }

    private fun openWindow() {
        val current = profile ?: return
        startScan(current)
        handler.postDelayed(endWindow, minOf(current.scanOnMillis, MAX_WINDOW_MILLIS))
    }

    private fun closeWindow() {
        val current = profile ?: return
        stopScan()
        handler.postDelayed(startWindow, if (current.scansContinuously) 0L else current.scanOffMillis)
    }

    private fun startScan(profile: RadioProfile) {
        val scanner = adapter.bluetoothLeScanner ?: return
        try {
            scanner.startScan(MeshGattProfile.scanFilters(), MeshGattProfile.scanSettings(profile.mode), callback)
            isScanning = true
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            isScanning = false
        }
    }

    private fun stopScan() {
        if (!isScanning) return
        isScanning = false
        try {
            adapter.bluetoothLeScanner?.stopScan(callback)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            return
        }
    }

    private fun report(result: ScanResult) {
        val record = result.scanRecord ?: return
        val service = ParcelUuid(MeshGattProfile.serviceUuid)
        if (record.serviceUuids?.contains(service) != true || profile == null) return
        val advertisedId = record.getServiceData(service)?.takeIf { it.size >= PeerId.SIZE_IN_BYTES }
        val peerId = advertisedId?.let { PeerId.of(it.copyOf(PeerId.SIZE_IN_BYTES)) }
        onFound(FoundPhone(result.device.address, peerId, result.rssi), result.device)
    }

    private companion object {
        const val MAX_WINDOW_MILLIS = 10 * 60 * 1000L
    }
}
