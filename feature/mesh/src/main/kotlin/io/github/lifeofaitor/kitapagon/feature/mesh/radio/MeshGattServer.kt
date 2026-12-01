package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Handler

/** What the server side of the radio reports, always on the radio thread. */
internal interface ServerEvents {
    fun onServiceReady()

    fun onClientConnected(device: BluetoothDevice)

    fun onClientDisconnected(device: BluetoothDevice)

    fun onClientMtu(
        device: BluetoothDevice,
        mtu: Int,
    )

    /** The other phone turned notifications on: from now on this phone can send it frames. */
    fun onClientSubscribed(device: BluetoothDevice)

    fun onClientFrame(
        device: BluetoothDevice,
        frame: ByteArray,
    )

    fun onNotificationSent(device: BluetoothDevice)
}

/**
 * The GATT server of the mesh: the service other phones connect to as clients. Android calls it from its own
 * threads; it answers the requests at once, as the protocol needs, and hands everything else to the radio thread.
 */
internal class MeshGattServer(
    private val context: Context,
    private val handler: Handler,
    private val events: ServerEvents,
) {
    private var server: BluetoothGattServer? = null

    val gattServer: BluetoothGattServer? get() = server

    val characteristic: BluetoothGattCharacteristic?
        get() = server?.getService(MeshGattProfile.serviceUuid)?.getCharacteristic(MeshGattProfile.characteristicUuid)

    /** Opens the server and adds the service; [ServerEvents.onServiceReady] follows once Android added it. */
    fun open(): Boolean =
        try {
            val manager = context.getSystemService(BluetoothManager::class.java)
            server = manager?.openGattServer(context, callback)
            server?.addService(MeshGattProfile.service()) == true
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            false
        }

    fun close() {
        try {
            server?.close()
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            server = null
        }
        server = null
    }

    private fun respond(
        device: BluetoothDevice,
        requestId: Int,
        status: Int,
        value: ByteArray?,
    ) {
        try {
            server?.sendResponse(device, requestId, status, 0, value)
        } catch (expectedIfThePermissionWasRevoked: SecurityException) {
            return
        }
    }

    private val callback =
        object : BluetoothGattServerCallback() {
            override fun onServiceAdded(
                status: Int,
                service: BluetoothGattService,
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) handler.post { events.onServiceReady() }
            }

            override fun onConnectionStateChange(
                device: BluetoothDevice,
                status: Int,
                newState: Int,
            ) {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> handler.post { events.onClientConnected(device) }
                    BluetoothProfile.STATE_DISCONNECTED -> handler.post { events.onClientDisconnected(device) }
                }
            }

            override fun onMtuChanged(
                device: BluetoothDevice,
                mtu: Int,
            ) {
                handler.post { events.onClientMtu(device, mtu) }
            }

            // Each write carries a whole frame; long writes in several parts are not part of the protocol.
            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                characteristic: BluetoothGattCharacteristic,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?,
            ) {
                val frame = value?.copyOf()
                val accepted =
                    characteristic.uuid == MeshGattProfile.characteristicUuid && !preparedWrite && offset == 0
                if (responseNeeded) respond(device, requestId, if (accepted) SUCCESS else NOT_SUPPORTED, null)
                if (accepted && frame != null) handler.post { events.onClientFrame(device, frame) }
            }

            override fun onDescriptorWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                descriptor: BluetoothGattDescriptor,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?,
            ) {
                if (responseNeeded) respond(device, requestId, SUCCESS, null)
                val subscribes =
                    descriptor.uuid == MeshGattProfile.notificationsDescriptorUuid &&
                        value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                if (subscribes) handler.post { events.onClientSubscribed(device) }
            }

            // BitChat declares the characteristic readable; there is nothing to read, so the answer is empty.
            override fun onCharacteristicReadRequest(
                device: BluetoothDevice,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic,
            ) {
                respond(device, requestId, SUCCESS, ByteArray(0))
            }

            override fun onNotificationSent(
                device: BluetoothDevice,
                status: Int,
            ) {
                handler.post { events.onNotificationSent(device) }
            }
        }

    private companion object {
        const val SUCCESS = BluetoothGatt.GATT_SUCCESS
        const val NOT_SUPPORTED = BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
    }
}
