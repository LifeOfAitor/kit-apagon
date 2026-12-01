package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import android.os.Handler

/** What a connection as client reports, always on the radio thread. */
internal interface ClientEvents {
    fun onServerReady(
        connection: MeshGattClient,
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        mtu: Int,
    )

    fun onServerFrame(
        connection: MeshGattClient,
        frame: ByteArray,
    )

    fun onServerWriteDone(connection: MeshGattClient)

    /** The connection ended, or never got ready; its resources are already released. */
    fun onServerClosed(connection: MeshGattClient)
}

/**
 * One connection as client to a phone that the search found, as BitChat makes it: connect, agree a large MTU,
 * find the service and turn notifications on. The steps only move forward, in that order, so a repeated report
 * from Android never makes a second link; anything missing on the way closes the connection.
 */
internal class MeshGattClient(
    val address: String,
    private val handler: Handler,
    private val events: ClientEvents,
) {
    private enum class Step { CONNECTING, AGREEING_MTU, DISCOVERING, SUBSCRIBING, READY, CLOSED }

    private val setup = Setup()
    private var connection: BluetoothGatt? = null

    // Android 17 adds a replacement that takes BluetoothGattConnectionSettings. No phone with Android 17 is
    // available to test it, and Android 17 still supports this call, so every version uses it for now.
    @Suppress("DEPRECATION")
    fun connect(
        context: Context,
        device: BluetoothDevice,
    ) {
        connection =
            try {
                device.connectGatt(context, false, GattCallback(), BluetoothDevice.TRANSPORT_LE)
            } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                null
            }
        if (connection == null) handler.post { events.onServerClosed(this) }
    }

    /** Ends the connection at once, ready or not; called from the radio thread when the mesh stops. */
    fun cancel() {
        connection?.let(setup::close)
    }

    /** The steps to a ready link. Every call comes from the radio thread. */
    private inner class Setup {
        private var step = Step.CONNECTING
        private var mtu = MeshGattProfile.DEFAULT_MTU
        private var characteristic: BluetoothGattCharacteristic? = null

        fun onConnectionChanged(
            gatt: BluetoothGatt,
            status: Int,
            newState: Int,
        ) {
            val connected = newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS
            when {
                !connected -> {
                    close(gatt)
                }

                step == Step.CONNECTING -> {
                    step = Step.AGREEING_MTU
                    // BitChat waits a moment: some phones fail an MTU request made right after connecting.
                    handler.postDelayed({ requestMtu(gatt) }, MTU_REQUEST_DELAY_MILLIS)
                }
            }
        }

        // The other phone may agree an MTU before this one asks; either way the first answer decides.
        fun onMtu(
            gatt: BluetoothGatt,
            agreed: Int,
            status: Int,
        ) {
            if (step != Step.AGREEING_MTU) return
            if (status == BluetoothGatt.GATT_SUCCESS && agreed > MeshGattProfile.DEFAULT_MTU) {
                mtu = agreed
                step = Step.DISCOVERING
                discoverServices(gatt)
            } else {
                close(gatt)
            }
        }

        fun onServices(
            gatt: BluetoothGatt,
            status: Int,
        ) {
            if (step != Step.DISCOVERING) return
            val found =
                gatt.getService(MeshGattProfile.serviceUuid)?.getCharacteristic(MeshGattProfile.characteristicUuid)
            val descriptor = found?.getDescriptor(MeshGattProfile.notificationsDescriptorUuid)
            if (status == BluetoothGatt.GATT_SUCCESS && found != null && descriptor != null) {
                characteristic = found
                step = Step.SUBSCRIBING
                if (!turnNotificationsOn(gatt, found, descriptor)) close(gatt)
            } else {
                close(gatt)
            }
        }

        fun onSubscribed(
            gatt: BluetoothGatt,
            status: Int,
        ) {
            val ready = characteristic
            if (step != Step.SUBSCRIBING) return
            if (status == BluetoothGatt.GATT_SUCCESS && ready != null) {
                step = Step.READY
                events.onServerReady(this@MeshGattClient, gatt, ready, mtu)
            } else {
                close(gatt)
            }
        }

        // Closing twice must report the end only once.
        fun close(gatt: BluetoothGatt) {
            if (step == Step.CLOSED) return
            step = Step.CLOSED
            try {
                gatt.disconnect()
                gatt.close()
            } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                // Without the permission Android has already dropped the connection.
            }
            events.onServerClosed(this@MeshGattClient)
        }

        private fun requestMtu(gatt: BluetoothGatt) {
            if (step != Step.AGREEING_MTU) return
            val accepted =
                try {
                    gatt.requestMtu(MeshGattProfile.REQUESTED_MTU)
                } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                    false
                }
            if (!accepted) close(gatt)
        }

        // Android refuses a request at once when it cannot even start it; the connection is then useless.
        private fun discoverServices(gatt: BluetoothGatt) {
            val accepted =
                try {
                    gatt.discoverServices()
                } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                    false
                }
            if (!accepted) close(gatt)
        }

        private fun turnNotificationsOn(
            gatt: BluetoothGatt,
            found: BluetoothGattCharacteristic,
            descriptor: BluetoothGattDescriptor,
        ): Boolean {
            val on = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            return try {
                gatt.setCharacteristicNotification(found, true) &&
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(descriptor, on) == BluetoothStatusCodes.SUCCESS
                    } else {
                        writeDescriptorBeforeAndroid13(gatt, descriptor, on)
                    }
            } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                false
            }
        }

        // Android 12 and older only have the write that reads the value from the descriptor.
        @Suppress("DEPRECATION")
        private fun writeDescriptorBeforeAndroid13(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            value: ByteArray,
        ): Boolean =
            try {
                descriptor.value = value
                gatt.writeDescriptor(descriptor)
            } catch (expectedIfThePermissionWasRevoked: SecurityException) {
                false
            }
    }

    /** Android calls back on its own threads; everything is handed to the radio thread in order. */
    private inner class GattCallback : BluetoothGattCallback() {
        override fun onConnectionStateChange(
            gatt: BluetoothGatt,
            status: Int,
            newState: Int,
        ) {
            handler.post { setup.onConnectionChanged(gatt, status, newState) }
        }

        override fun onMtuChanged(
            gatt: BluetoothGatt,
            mtu: Int,
            status: Int,
        ) {
            handler.post { setup.onMtu(gatt, mtu, status) }
        }

        override fun onServicesDiscovered(
            gatt: BluetoothGatt,
            status: Int,
        ) {
            handler.post { setup.onServices(gatt, status) }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            handler.post { setup.onSubscribed(gatt, status) }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            val frame = value.copyOf()
            handler.post { events.onServerFrame(this@MeshGattClient, frame) }
        }

        // Android 12 and older call only this one, with the value in the characteristic.
        @Deprecated("Replaced in Android 13 by the method that receives the value.")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            val frame = characteristic.value?.copyOf() ?: return
            handler.post { events.onServerFrame(this@MeshGattClient, frame) }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            handler.post { events.onServerWriteDone(this@MeshGattClient) }
        }
    }

    private companion object {
        const val MTU_REQUEST_DELAY_MILLIS = 200L
    }
}
