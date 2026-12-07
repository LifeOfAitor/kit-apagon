package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothStatusCodes
import android.os.Build

/**
 * A link to a nearby phone that is ready to carry frames. It writes one frame at a time and starts the next when
 * Android says the write finished. Every call comes from the radio thread.
 */
internal abstract class RadioLink(
    val name: String,
    val address: String,
    var maxFrameSize: Int,
) {
    private val queue = LinkWriteQueue()

    /** Counts the writes, so a watchdog that gave up on one does not cut the next short. */
    var writeNumber = 0
        private set

    /** Queues a frame; [onWriteStarted] receives the number of every write that starts. */
    fun send(
        frame: ByteArray,
        onWriteStarted: (Int) -> Unit,
    ) {
        queue.add(frame)?.let { start(it, onWriteStarted) }
    }

    /** Android finished the write in progress, or the radio stopped waiting for it. */
    fun onWriteFinished(onWriteStarted: (Int) -> Unit) {
        queue.finished()?.let { start(it, onWriteStarted) }
    }

    abstract fun close()

    /** Starts writing a frame; false if Android refused it at once. */
    protected abstract fun write(frame: ByteArray): Boolean

    private fun start(
        frame: ByteArray,
        onWriteStarted: (Int) -> Unit,
    ) {
        writeNumber++
        if (write(frame)) onWriteStarted(writeNumber) else onWriteFinished(onWriteStarted)
    }
}

/** A link where this phone is the client: it writes to the other phone's characteristic without response. */
internal class ClientLink(
    name: String,
    address: String,
    maxFrameSize: Int,
    private val gatt: BluetoothGatt,
    private val characteristic: BluetoothGattCharacteristic,
) : RadioLink(name, address, maxFrameSize) {
    override fun write(frame: ByteArray): Boolean =
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(characteristic, frame, NO_RESPONSE) == BluetoothStatusCodes.SUCCESS
            } else {
                writeBeforeAndroid13(frame)
            }
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }

    override fun close() {
        try {
            gatt.disconnect()
            gatt.close()
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            gatt.close()
        }
    }

    // Android 12 and older only have the write that reads the value from the characteristic.
    @Suppress("DEPRECATION")
    private fun writeBeforeAndroid13(frame: ByteArray): Boolean =
        try {
            characteristic.writeType = NO_RESPONSE
            characteristic.value = frame
            gatt.writeCharacteristic(characteristic)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }

    private companion object {
        const val NO_RESPONSE = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
    }
}

/** A link where this phone is the server: it notifies the other phone, which subscribed to the characteristic. */
internal class ServerLink(
    name: String,
    address: String,
    maxFrameSize: Int,
    private val server: BluetoothGattServer,
    private val device: BluetoothDevice,
    private val characteristic: BluetoothGattCharacteristic,
) : RadioLink(name, address, maxFrameSize) {
    override fun write(frame: ByteArray): Boolean =
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                server.notifyCharacteristicChanged(device, characteristic, false, frame) == BluetoothStatusCodes.SUCCESS
            } else {
                notifyBeforeAndroid13(frame)
            }
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }

    override fun close() {
        try {
            server.cancelConnection(device)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            return
        }
    }

    // Android 12 and older only have the notification that reads the value from the characteristic.
    @Suppress("DEPRECATION")
    private fun notifyBeforeAndroid13(frame: ByteArray): Boolean =
        try {
            characteristic.value = frame
            server.notifyCharacteristicChanged(device, characteristic, false)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }
}
