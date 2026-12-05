package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.app.Application
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.util.UUID

/** Records what a client connection reports, in order. */
internal class RecordingClientEvents : ClientEvents {
    val log = mutableListOf<String>()

    override fun onServerReady(
        connection: MeshGattClient,
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        mtu: Int,
    ) {
        log += "ready $mtu"
    }

    override fun onServerFrame(
        connection: MeshGattClient,
        frame: ByteArray,
    ) {
        log += "frame ${frame.size}"
    }

    override fun onServerWriteDone(connection: MeshGattClient) {
        log += "written"
    }

    override fun onServerClosed(connection: MeshGattClient) {
        log += "closed"
    }
}

@RunWith(AndroidJUnit4::class)
class MeshGattClientTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private val device = adapter.getRemoteDevice("00:11:22:33:44:66")
    private val events = RecordingClientEvents()
    private val client = MeshGattClient(device.address, Handler(Looper.getMainLooper()), events)
    private lateinit var gatt: BluetoothGatt

    @Before
    fun connect() {
        shadowOf(adapter).setEnabled(true)
        client.connect(context, device)
        gatt = shadowOf(device).bluetoothGatts.single()
    }

    private fun callback() = shadowOf(gatt).gattCallback

    private fun idle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

    private fun prepareTheService(service: BluetoothGattService = MeshGattProfile.service()) {
        shadowOf(gatt).addDiscoverableService(service)
        service.getCharacteristic(MeshGattProfile.characteristicUuid)?.let {
            shadowOf(gatt).allowCharacteristicNotification(it)
        }
    }

    private fun connected() {
        callback().onConnectionStateChange(gatt, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_CONNECTED)
    }

    // Robolectric answers the MTU request, the search for services and the descriptor write by itself.
    @Test
    fun itIsReadyOnceTheMtuTheServiceAndTheNotificationsAreAgreed() {
        prepareTheService()

        connected()
        idle()

        assertEquals(listOf("ready 517"), events.log)
    }

    @Test
    fun aRepeatedMtuReportDoesNotMakeASecondLink() {
        prepareTheService()
        connected()
        idle()

        callback().onMtuChanged(gatt, 185, BluetoothGatt.GATT_SUCCESS)
        idle()

        assertEquals(listOf("ready 517"), events.log)
    }

    @Test
    fun anMtuAgreedByTheOtherPhoneBeforeTheRequestIsKept() {
        prepareTheService()
        connected()

        callback().onMtuChanged(gatt, 185, BluetoothGatt.GATT_SUCCESS)
        idle()

        assertEquals(listOf("ready 185"), events.log)
    }

    @Test
    fun aPhoneThatOnlyOffersTheDefaultMtuIsLeft() {
        prepareTheService()
        connected()

        callback().onMtuChanged(gatt, 23, BluetoothGatt.GATT_SUCCESS)
        idle()

        assertEquals(listOf("closed"), events.log)
    }

    @Test
    fun aPhoneWithoutTheServiceIsLeft() {
        prepareTheService(BluetoothGattService(UUID.randomUUID(), PRIMARY))

        connected()
        idle()

        assertEquals(listOf("closed"), events.log)
    }

    @Test
    fun framesAndConfirmedWritesAreReported() {
        val characteristic = MeshGattProfile.service().getCharacteristic(MeshGattProfile.characteristicUuid)

        receive(characteristic, ByteArray(30))
        callback().onCharacteristicWrite(gatt, characteristic, BluetoothGatt.GATT_SUCCESS)
        idle()

        assertEquals(listOf("frame 30", "written"), events.log)
    }

    // Android 12 and older only have the call that leaves the value in the characteristic.
    @Suppress("DEPRECATION")
    private fun receive(
        characteristic: BluetoothGattCharacteristic,
        frame: ByteArray,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            callback().onCharacteristicChanged(gatt, characteristic, frame)
        } else {
            characteristic.value = frame
            callback().onCharacteristicChanged(gatt, characteristic)
        }
    }

    @Test
    fun theEndIsReportedOnceHoweverManyTimesItHappens() {
        callback().onConnectionStateChange(gatt, BluetoothGatt.GATT_SUCCESS, BluetoothProfile.STATE_DISCONNECTED)
        callback().onConnectionStateChange(gatt, BluetoothGatt.GATT_FAILURE, BluetoothProfile.STATE_DISCONNECTED)
        idle()
        client.cancel()

        assertEquals(listOf("closed"), events.log)
    }

    private companion object {
        const val PRIMARY = BluetoothGattService.SERVICE_TYPE_PRIMARY
    }
}
