package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseSettings
import android.os.Handler
import android.os.Looper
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
import org.robolectric.Shadows.shadowOf
import java.time.Duration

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

/** Records the calls to Android and keeps the callbacks, so the test decides when Android answers. */
private class RecordingAdvertisingCalls : AdvertisingCalls {
    val log = mutableListOf<String>()
    val callbacks = mutableListOf<AdvertiseCallback>()
    var canAdvertise = true

    override fun start(
        mode: RadioMode,
        callback: AdvertiseCallback,
    ): Boolean {
        if (canAdvertise) {
            log += "start $mode"
            callbacks += callback
        }
        return canAdvertise
    }

    override fun stop(callback: AdvertiseCallback) {
        log += "stop ${callbacks.indexOf(callback)}"
    }
}

@RunWith(AndroidJUnit4::class)
class MeshAdvertiserStatesTest {
    private val calls = RecordingAdvertisingCalls()
    private val failing = mutableListOf<Boolean>()
    private val advertiser = MeshAdvertiser(calls, Handler(Looper.getMainLooper())) { failing += it }
    private val settings = AdvertiseSettings.Builder().build()

    private fun started(index: Int) {
        calls.callbacks[index].onStartSuccess(settings)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun failed(
        index: Int,
        errorCode: Int,
    ) {
        calls.callbacks[index].onStartFailure(errorCode)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun advance(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    @Test
    fun aChangeOfModeWaitsUntilTheFirstAdvertisementStartedAndThenReplacesIt() {
        advertiser.start(RadioMode.BALANCED)
        advertiser.start(RadioMode.PERFORMANCE)
        val beforeAndroidAnswers = calls.log.toList()

        started(0)

        assertEquals(listOf("start BALANCED"), beforeAndroidAnswers)
        assertEquals(listOf("start BALANCED", "stop 0", "start PERFORMANCE"), calls.log)
    }

    @Test
    fun theSameModeAgainDoesNotRestartIt() {
        advertiser.start(RadioMode.BALANCED)
        started(0)

        advertiser.start(RadioMode.BALANCED)

        assertEquals(listOf("start BALANCED"), calls.log)
    }

    @Test
    fun anAdvertisementClosedWhileStartingIsStoppedAsSoonAsItStartsWithoutTheRadioThread() {
        advertiser.start(RadioMode.BALANCED)
        advertiser.close()

        calls.callbacks[0].onStartSuccess(settings)

        assertEquals(listOf("start BALANCED", "stop 0", "stop 0"), calls.log)
    }

    @Test
    fun aPassingFailureIsRetriedLater() {
        advertiser.start(RadioMode.BALANCED)

        calls.callbacks[0].onStartFailure(AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR)
        advance(4)
        val beforeTheRetry = calls.log.size
        advance(1)

        assertEquals(1, beforeTheRetry)
        assertEquals(listOf("start BALANCED", "start BALANCED"), calls.log)
    }

    @Test
    fun aPermanentFailureIsNotRetried() {
        advertiser.start(RadioMode.BALANCED)

        calls.callbacks[0].onStartFailure(AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED)
        advance(60)

        assertEquals(listOf("start BALANCED"), calls.log)
    }

    @Test
    fun aPhoneThatCannotAdvertiseAtAllSaysSoAtOnce() {
        calls.canAdvertise = false

        advertiser.start(RadioMode.BALANCED)

        assertEquals(listOf(true), failing)
    }

    @Test
    fun aFailureThatWillNotPassIsReportedAtOnce() {
        advertiser.start(RadioMode.BALANCED)

        failed(0, AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED)

        assertEquals(listOf(true), failing)
    }

    @Test
    fun aPassingFailureIsReportedOnlyWhenTheRetryFailsToo() {
        advertiser.start(RadioMode.BALANCED)
        failed(0, AdvertiseCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS)
        val afterTheFirstFailure = failing.toList()

        advance(5)
        failed(1, AdvertiseCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS)

        assertEquals(emptyList<Boolean>(), afterTheFirstFailure)
        assertEquals(listOf(true), failing)
    }

    @Test
    fun anAdvertisementThatStartsAfterFailingSaysThePhoneIsVisibleAgain() {
        advertiser.start(RadioMode.BALANCED)
        failed(0, AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR)
        advance(5)
        failed(1, AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR)
        advance(10)

        started(2)

        assertEquals(listOf(true, false), failing)
    }

    @Test
    fun anAdvertisementAlreadyRunningIsNotAFailure() {
        advertiser.start(RadioMode.BALANCED)

        failed(0, AdvertiseCallback.ADVERTISE_FAILED_ALREADY_STARTED)
        advance(60)

        assertEquals(emptyList<Boolean>(), failing)
        assertEquals(listOf("start BALANCED"), calls.log)
    }

    @Test
    fun aClosedAdvertiserDoesNotRetry() {
        advertiser.start(RadioMode.BALANCED)
        calls.callbacks[0].onStartFailure(AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR)
        shadowOf(Looper.getMainLooper()).idle()

        advertiser.close()
        advance(60)

        assertEquals(listOf("start BALANCED"), calls.log)
    }
}
