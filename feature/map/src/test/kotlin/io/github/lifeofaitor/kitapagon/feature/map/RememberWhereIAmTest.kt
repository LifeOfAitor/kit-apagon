package io.github.lifeofaitor.kitapagon.feature.map

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class RememberWhereIAmTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val mapArea = GeographicBounds(west = -3.9, south = 40.3, east = -3.5, north = 40.6)
    private var isOn by mutableStateOf(true)
    private lateinit var whereIAm: WhereIAm

    @Before
    fun switchTheLocationOn() {
        shadowOf(context).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(locationManager).setLocationEnabled(true)
        shadowOf(locationManager).setProviderEnabled(LocationManager.GPS_PROVIDER, true)
    }

    @Test
    fun aNewSearchNeverShowsThePositionOfTheLastOne() {
        showWhereIAm()
        hear(gpsReading())
        composeRule.runOnIdle { assertTrue(whereIAm is WhereIAm.Found) }

        isOn = false
        composeRule.runOnIdle { assertEquals(WhereIAm.Off, whereIAm) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(5))
        isOn = true

        composeRule.runOnIdle { assertEquals(STARTED, whereIAm) }
    }

    @Test
    fun leavingTheAppSwitchesTheGpsOffAndComingBackSearchesAgain() {
        showWhereIAm()
        hear(gpsReading())
        composeRule.runOnIdle { assertTrue(whereIAm is WhereIAm.Found) }

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.runOnIdle { assertFalse(isListening()) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(5))
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        composeRule.runOnIdle {
            assertTrue(isListening())
            assertEquals(STARTED, whereIAm)
        }
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.BAKLAVA])
    fun saysHowManySatellitesTheGpsHearsWhileSearching() {
        showWhereIAm()

        shadowOf(locationManager).simulateGnssStatus(gnssStatusOf(30f, 31f, 28f, 25f))

        composeRule.runOnIdle { assertEquals(WhereIAm.Searching(satellitesHeard = 4, isTakingLong = false), whereIAm) }
    }

    @Test
    fun aSearchWithoutAPositionTakesLongAfterTwoMinutes() {
        composeRule.mainClock.autoAdvance = false
        showWhereIAm()
        composeRule.mainClock.advanceTimeBy(TWO_MINUTES_MILLIS - 1_000)
        composeRule.runOnIdle { assertEquals(STARTED, whereIAm) }

        composeRule.mainClock.advanceTimeBy(2_000)

        composeRule.runOnIdle { assertEquals(WhereIAm.Searching(satellitesHeard = 0, isTakingLong = true), whereIAm) }
    }

    @Test
    fun turningItOffSwitchesTheGpsOff() {
        showWhereIAm()
        composeRule.runOnIdle { assertTrue(isListening()) }

        isOn = false

        composeRule.runOnIdle { assertFalse(isListening()) }
    }

    @Test
    fun withTheLocationOfThePhoneOffTheGpsStaysOff() {
        shadowOf(locationManager).setLocationEnabled(false)

        showWhereIAm()

        composeRule.runOnIdle {
            assertEquals(WhereIAm.LocationSwitchedOff, whereIAm)
            assertFalse(isListening())
        }
    }

    private fun showWhereIAm() {
        composeRule.setContent { whereIAm = rememberWhereIAm(isOn, mapArea) }
    }

    private fun isListening() = shadowOf(locationManager).getLocationRequests(LocationManager.GPS_PROVIDER).isNotEmpty()

    private fun hear(location: Location) {
        shadowOf(locationManager).simulateLocation(location)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
    }

    private fun gpsReading() =
        Location(LocationManager.GPS_PROVIDER).apply {
            latitude = 40.4168
            longitude = -3.7038
            accuracy = 8f
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }

    private companion object {
        val STARTED = WhereIAm.Searching(satellitesHeard = 0, isTakingLong = false)
        const val TWO_MINUTES_MILLIS = 120_000L
    }
}
