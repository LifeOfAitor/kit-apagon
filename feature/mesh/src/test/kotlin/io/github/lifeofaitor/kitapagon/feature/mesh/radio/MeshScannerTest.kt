package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.app.Application
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanRecord
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import io.github.lifeofaitor.kitapagon.core.mesh.RadioProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MeshScannerTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private val found = mutableListOf<FoundPhone>()
    private val scanner = MeshScanner(adapter, Handler(Looper.getMainLooper())) { phone, _ -> found += phone }
    private val balanced = RadioProfile.of(RadioConditions(80, isCharging = false, isAppOpen = true, false))
    private val peer = PeerId.of(ByteArray(8) { 0x21 })

    @Before
    fun turnBluetoothOn() {
        shadowOf(adapter).setEnabled(true)
    }

    private fun activeScans() = shadowOf(adapter.bluetoothLeScanner).activeScans

    private fun advance(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    @Test
    fun itSearchesOnlyForTheBitChatServiceWithTheSettingsOfTheMode() {
        scanner.start(balanced)

        val scan = activeScans().single()
        assertEquals(ParcelUuid(MeshGattProfile.serviceUuid), scan.scanFilters().single().serviceUuid)
        assertEquals(ScanSettings.SCAN_MODE_BALANCED, checkNotNull(scan.scanSettings()).scanMode)
    }

    @Test
    fun itSearchesEightSecondsOfEachTen() {
        scanner.start(balanced)

        advance(8)
        val pausedAfterTheWindow = activeScans().isEmpty()
        advance(2)

        assertTrue(pausedAfterTheWindow)
        assertEquals(1, activeScans().size)
    }

    @Test
    fun restartingStartsAFreshWindowAtOnce() {
        scanner.start(balanced)

        advance(7)
        scanner.restart()
        advance(2)

        assertEquals(1, activeScans().size)
    }

    @Test
    fun restartingDoesNothingWhileStopped() {
        scanner.restart()

        assertTrue(activeScans().isEmpty())
    }

    @Test
    fun aPhoneAdvertisingTheServiceIsReportedWithItsIdentifierAndSignal() {
        scanner.start(balanced)

        report(advertisement(MeshGattProfile.serviceUuid, peer.toByteArray()), rssi = -70)
        report(advertisement(UUID.randomUUID(), null), rssi = -40)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(listOf(FoundPhone("00:11:22:33:44:77", peer, -70)), found)
    }

    @Test
    fun stoppingEndsTheSearchForGood() {
        scanner.start(balanced)

        scanner.stop()
        advance(30)

        assertTrue(activeScans().isEmpty())
    }

    private fun report(
        record: ScanRecord,
        rssi: Int,
    ) {
        val device = adapter.getRemoteDevice("00:11:22:33:44:77")
        val result =
            ScanResult(device, CONNECTABLE_LEGACY, PHY_1M, ScanResult.PHY_UNUSED, NO_SET, NO_POWER, rssi, 0, record, 0)
        checkNotNull(activeScans().single().scanCallback()).onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result)
    }

    // ScanRecord has no public constructor; Android builds it from the bytes of the advertisement.
    private fun advertisement(
        service: UUID,
        serviceData: ByteArray?,
    ): ScanRecord {
        val uuid = littleEndian(service)
        val bytes = mutableListOf<Byte>()
        bytes += listOf(2, 0x01, 0x06).map(Int::toByte)
        bytes += listOf(17, 0x07).map(Int::toByte) + uuid.toList()
        if (serviceData !=
            null
        ) {
            bytes += listOf(17 + serviceData.size, 0x21).map(Int::toByte) + uuid.toList() + serviceData.toList()
        }
        val parse = ScanRecord::class.java.getMethod("parseFromBytes", ByteArray::class.java)
        return parse.invoke(null, bytes.toByteArray()) as ScanRecord
    }

    private fun littleEndian(uuid: UUID): ByteArray =
        ByteBuffer
            .allocate(16)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putLong(uuid.leastSignificantBits)
            .putLong(uuid.mostSignificantBits)
            .array()

    private companion object {
        const val CONNECTABLE_LEGACY = 0x11
        const val PHY_1M = 1
        const val NO_SET = ScanResult.SID_NOT_PRESENT
        const val NO_POWER = ScanResult.TX_POWER_NOT_PRESENT
    }
}
