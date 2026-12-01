package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.le.AdvertiseSettings
import android.os.ParcelUuid
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What the phone advertises. Robolectric does not simulate an advertisement with a scan response, which is the one
 * BitChat uses, so the advertising itself is checked on a real phone with `dumpsys bluetooth_manager`.
 */
@RunWith(AndroidJUnit4::class)
class MeshAdvertiserTest {
    private val peer = PeerId.of(ByteArray(8) { 0x31 })

    @Test
    fun theAdvertisementCarriesTheServiceWithoutThePhonesName() {
        val data = MeshGattProfile.advertiseData()

        assertEquals(listOf(ParcelUuid(MeshGattProfile.serviceUuid)), data.serviceUuids)
        assertFalse(data.includeDeviceName)
        assertFalse(data.includeTxPowerLevel)
    }

    @Test
    fun theScanResponseCarriesTheIdentifierOfThePhone() {
        val response = MeshGattProfile.scanResponse(peer)

        assertArrayEquals(peer.toByteArray(), response.serviceData[ParcelUuid(MeshGattProfile.serviceUuid)])
        assertFalse(response.includeDeviceName)
    }

    @Test
    fun theRadioWorksHarderOnlyWhenTheModeAllows() {
        val modes = RadioMode.entries.map { MeshGattProfile.advertiseSettings(it) }

        assertEquals(
            listOf(LOW_LATENCY, BALANCED, LOW_POWER, LOW_POWER),
            modes.map { it.mode },
        )
        assertEquals(listOf(HIGH, MEDIUM, LOW, ULTRA_LOW), modes.map { it.txPowerLevel })
        assertTrue(modes.all { it.isConnectable && it.timeout == 0 })
    }

    private companion object {
        const val LOW_LATENCY = AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY
        const val BALANCED = AdvertiseSettings.ADVERTISE_MODE_BALANCED
        const val LOW_POWER = AdvertiseSettings.ADVERTISE_MODE_LOW_POWER
        const val HIGH = AdvertiseSettings.ADVERTISE_TX_POWER_HIGH
        const val MEDIUM = AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM
        const val LOW = AdvertiseSettings.ADVERTISE_TX_POWER_LOW
        const val ULTRA_LOW = AdvertiseSettings.ADVERTISE_TX_POWER_ULTRA_LOW
    }
}
