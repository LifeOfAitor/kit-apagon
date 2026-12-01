package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBluetoothGattServer

/** Records what the server reports, in order. */
internal class RecordingServerEvents : ServerEvents {
    val log = mutableListOf<String>()

    override fun onServiceReady() {
        log += "ready"
    }

    override fun onClientConnected(device: BluetoothDevice) {
        log += "connected"
    }

    override fun onClientDisconnected(device: BluetoothDevice) {
        log += "disconnected"
    }

    override fun onClientMtu(
        device: BluetoothDevice,
        mtu: Int,
    ) {
        log += "mtu $mtu"
    }

    override fun onClientSubscribed(device: BluetoothDevice) {
        log += "subscribed"
    }

    override fun onClientFrame(
        device: BluetoothDevice,
        frame: ByteArray,
    ) {
        log += "frame ${frame.size}"
    }

    override fun onNotificationSent(device: BluetoothDevice) {
        log += "sent"
    }
}

@RunWith(AndroidJUnit4::class)
class MeshGattServerTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private val events = RecordingServerEvents()
    private val server = MeshGattServer(context, Handler(Looper.getMainLooper()), events)
    private val device = adapter.getRemoteDevice("00:11:22:33:44:55")

    @Before
    fun open() {
        shadowOf(adapter).setEnabled(true)
        server.open()
    }

    private fun callback() =
        Shadow.extract<ShadowBluetoothGattServer>(checkNotNull(server.gattServer)).gattServerCallback

    private fun characteristic() = MeshGattProfile.service().getCharacteristic(MeshGattProfile.characteristicUuid)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun theServiceHasOneCharacteristicThatTakesWritesAndNotifiesAsBitChatExpects() {
        val characteristic = characteristic()
        val properties = characteristic.properties

        assertEquals(MeshGattProfile.serviceUuid, MeshGattProfile.service().uuid)
        assertTrue(properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0)
        assertTrue(properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0)
        assertTrue(properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0)
        assertNotNull(characteristic.getDescriptor(MeshGattProfile.notificationsDescriptorUuid))
    }

    @Test
    fun aClientThatConnectsAgreesAnMtuAndWritesAWholeFrameIsReported() {
        callback().onConnectionStateChange(device, 0, BluetoothProfile.STATE_CONNECTED)
        callback().onMtuChanged(device, 517)
        callback().onCharacteristicWriteRequest(device, 1, characteristic(), false, true, 0, ByteArray(40))
        idle()

        assertEquals(listOf("connected", "mtu 517", "frame 40"), events.log)
    }

    @Test
    fun aLongWriteInSeveralPartsIsNotTakenForAFrame() {
        callback().onCharacteristicWriteRequest(device, 1, characteristic(), true, true, 0, ByteArray(40))
        callback().onCharacteristicWriteRequest(device, 2, characteristic(), false, true, 20, ByteArray(40))
        idle()

        assertEquals(emptyList<String>(), events.log)
    }

    @Test
    fun onlyTurningNotificationsOnMakesTheClientASubscriber() {
        val descriptor = characteristic().getDescriptor(MeshGattProfile.notificationsDescriptorUuid)

        callback().onDescriptorWriteRequest(
            device,
            1,
            descriptor,
            false,
            true,
            0,
            BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE,
        )
        callback().onDescriptorWriteRequest(
            device,
            2,
            descriptor,
            false,
            true,
            0,
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE,
        )
        idle()

        assertEquals(listOf("subscribed"), events.log)
    }

    @Test
    fun aClientThatLeavesIsReported() {
        callback().onConnectionStateChange(device, 0, BluetoothProfile.STATE_DISCONNECTED)
        idle()

        assertEquals(listOf("disconnected"), events.log)
    }
}
