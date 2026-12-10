package io.github.lifeofaitor.kitapagon.feature.map

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class DevicePositionsTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val locationManager = context.getSystemService(LocationManager::class.java)

    @Before
    fun switchTheLocationOn() {
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(locationManager).setLocationEnabled(true)
        shadowOf(locationManager).setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadowOf(locationManager).setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        // Leaves room to place readings in the past.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofHours(1))
    }

    @Test
    fun followsThePositionAsItGetsMorePrecise() =
        runTest {
            DevicePositions.bestOf(context).test {
                hear(reading(LocationManager.GPS_PROVIDER, accuracyMeters = 30f))
                assertEquals(30f, awaitItem().accuracyMeters)

                hear(reading(LocationManager.GPS_PROVIDER, accuracyMeters = 6f))
                assertEquals(6f, awaitItem().accuracyMeters)
            }
        }

    @Test
    fun aRoughNetworkPositionDoesNotHideARecentGpsOne() =
        runTest {
            DevicePositions.bestOf(context).test {
                hear(reading(LocationManager.GPS_PROVIDER, accuracyMeters = 6f))
                assertEquals(6f, awaitItem().accuracyMeters)

                hear(reading(LocationManager.NETWORK_PROVIDER, accuracyMeters = 400f))
                expectNoEvents()
            }
        }

    @Test
    fun showsARecentPositionAtOnceButNotAnOldOne() =
        runTest {
            // Heard before anyone looked, so they are only the last known positions.
            hear(reading(LocationManager.NETWORK_PROVIDER, accuracyMeters = 50f, ageMillis = 10_000))
            hear(reading(LocationManager.GPS_PROVIDER, accuracyMeters = 5f, ageMillis = 600_000))

            DevicePositions.bestOf(context).test {
                assertEquals(50f, awaitItem().accuracyMeters)
                expectNoEvents()
            }
        }

    @Test
    fun leavesOutReadingsThatDoNotSayHowPreciseTheyAre() =
        runTest {
            DevicePositions.bestOf(context).test {
                hear(reading(LocationManager.GPS_PROVIDER, accuracyMeters = null))
                expectNoEvents()
            }
        }

    @Test
    fun theRadioListensOnlyWhileTheMapLooks() =
        runTest {
            DevicePositions.bestOf(context).test {
                assertTrue(isListening(LocationManager.GPS_PROVIDER))
                assertTrue(isListening(LocationManager.NETWORK_PROVIDER))
                cancelAndIgnoreRemainingEvents()
            }

            assertFalse(isListening(LocationManager.GPS_PROVIDER))
            assertFalse(isListening(LocationManager.NETWORK_PROVIDER))
        }

    @Test
    fun withoutThePreciseLocationNothingIsRead() =
        runTest {
            shadowOf(context).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

            DevicePositions.bestOf(context).test { awaitComplete() }

            assertFalse(isListening(LocationManager.GPS_PROVIDER))
        }

    // The list also has satellites the GPS only expects from its almanac, without any signal.
    @Test
    @Config(sdk = [Build.VERSION_CODES.BAKLAVA])
    fun countsOnlyTheSatellitesTheGpsHears() =
        runTest {
            DevicePositions.satellitesHeardBy(context).test {
                shadowOf(locationManager).simulateGnssStatus(gnssStatusOf(32f, 0f))
                shadowOf(Looper.getMainLooper()).idle()
                assertEquals(1, awaitItem())
            }
        }

    @Test
    fun withoutThePreciseLocationNoSatelliteIsHeard() =
        runTest {
            shadowOf(context).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)

            DevicePositions.satellitesHeardBy(context).test { awaitComplete() }
        }

    @Test
    fun readsWhichLocationPermissionTheAppHas() {
        assertEquals(LocationPermission.PRECISE, DevicePositions.permissionOf(context))

        shadowOf(context).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertEquals(LocationPermission.APPROXIMATE, DevicePositions.permissionOf(context))

        shadowOf(context).denyPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertEquals(LocationPermission.NONE, DevicePositions.permissionOf(context))
    }

    private fun isListening(provider: String) = shadowOf(locationManager).getLocationRequests(provider).isNotEmpty()

    // Like Android, Robolectric drops readings that come sooner than the interval the app asked for.
    private fun hear(location: Location) {
        shadowOf(locationManager).simulateLocation(location)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    }

    private fun reading(
        provider: String,
        accuracyMeters: Float?,
        ageMillis: Long = 0,
    ) = Location(provider).apply {
        latitude = 40.4168
        longitude = -3.7038
        accuracyMeters?.let { accuracy = it }
        time = System.currentTimeMillis() - ageMillis
        elapsedRealtimeNanos = (SystemClock.elapsedRealtime() - ageMillis) * NANOS_PER_MILLI
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
