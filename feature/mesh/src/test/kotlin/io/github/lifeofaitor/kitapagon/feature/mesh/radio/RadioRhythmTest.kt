package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.app.Application
import android.bluetooth.BluetoothManager
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** When the phone searches, depending on the location; the search windows themselves are in MeshScannerTest. */
@RunWith(AndroidJUnit4::class)
class RadioRhythmTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private val handler = Handler(Looper.getMainLooper())
    private val appOpen = RadioConditions(80, isCharging = false, isAppOpen = true, hasDirectLinks = false)

    @Before
    fun turnBluetoothOn() {
        shadowOf(adapter).setEnabled(true)
    }

    private fun rhythm(
        sdkInt: Int,
        isLocationOn: Boolean,
    ) = RadioRhythm(
        handler = handler,
        scanner = MeshScanner(adapter, handler) { _, _ -> },
        advertiser = null,
        sdkInt = sdkInt,
        isLocationOn = isLocationOn,
        announce = {},
    )

    private fun isSearching() = shadowOf(adapter.bluetoothLeScanner).activeScans.isNotEmpty()

    @Test
    fun upToAndroid11ItDoesNotSearchWithTheLocationOff() {
        rhythm(sdkInt = 30, isLocationOn = false).apply(appOpen)

        assertFalse(isSearching())
    }

    @Test
    fun itStartsSearchingWhenTheLocationComesOn() {
        val rhythm = rhythm(sdkInt = 26, isLocationOn = false).also { it.apply(appOpen) }

        rhythm.setLocationOn(true)

        assertTrue(isSearching())
    }

    @Test
    fun itStopsSearchingWhenTheLocationGoesOff() {
        val rhythm = rhythm(sdkInt = 30, isLocationOn = true).also { it.apply(appOpen) }
        val withTheLocationOn = isSearching()

        rhythm.setLocationOn(false)

        assertTrue(withTheLocationOn)
        assertFalse(isSearching())
    }

    @Test
    fun onAndroid10TheLocationComingOnDoesNotSearchWithTheAppClosed() {
        val rhythm = rhythm(sdkInt = 29, isLocationOn = false).also { it.apply(appOpen.copy(isAppOpen = false)) }

        rhythm.setLocationOn(true)

        assertFalse(isSearching())
    }

    @Test
    fun fromAndroid12TheLocationDoesNotMatter() {
        rhythm(sdkInt = 31, isLocationOn = false).apply(appOpen)

        assertTrue(isSearching())
    }
}
