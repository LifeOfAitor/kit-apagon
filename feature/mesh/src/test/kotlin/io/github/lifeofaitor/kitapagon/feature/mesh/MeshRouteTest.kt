package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Activity
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivity

@RunWith(AndroidJUnit4::class)
class MeshRouteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val session = MeshSession()

    @Before
    fun grantEverythingTheMeshUses() {
        val sdkInt = Build.VERSION.SDK_INT
        val permissions = MeshPermissions.required(sdkInt) + MeshPermissions.optional(sdkInt)
        shadowOf(application).grantPermissions(*permissions.toTypedArray())
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, true)
    }

    @Test
    fun withBluetoothOnItTurnsOnWithoutAskingForIt() {
        switchBluetooth(on = true)
        show()

        pressTurnOn()

        assertTrue(session.status.value is MeshStatus.On)
        assertEquals(MeshService::class.java.name, shadowOf(application).nextStartedService.component?.className)
        assertNull(activity().nextStartedActivityForResult)
        assertFalse(session.wasBluetoothTurnedOnForTheMesh.value)
    }

    @Test
    fun withBluetoothOffItAsksTheSystemAndTurnsOnOnlyOnceItIsOn() {
        switchBluetooth(on = false)
        show()

        pressTurnOn()
        val request = nextBluetoothRequest()
        assertEquals(MeshStatus.Off(), session.status.value)
        switchBluetooth(on = true)
        answer(request, Activity.RESULT_OK)

        assertTrue(session.status.value is MeshStatus.On)
        assertTrue(session.wasBluetoothTurnedOnForTheMesh.value)
    }

    @Test
    fun afterTurningOffItSuggestsTurningOffTheBluetoothItAskedFor() {
        switchBluetooth(on = false)
        show()
        pressTurnOn()
        val request = nextBluetoothRequest()
        switchBluetooth(on = true)
        answer(request, Activity.RESULT_OK)

        composeRule.onNodeWithText("Apagar").assertIsDisplayed().performClick()

        composeRule.onNodeWithText("puedes desactivarlo", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ifTheRequestIsRefusedItStaysOffAndSaysBluetoothIsNeeded() {
        switchBluetooth(on = false)
        show()

        pressTurnOn()
        answer(nextBluetoothRequest(), Activity.RESULT_CANCELED)

        assertEquals(MeshStatus.Off(), session.status.value)
        composeRule.onNodeWithText("necesita el Bluetooth activado", substring = true).performScrollTo()
    }

    // On a small phone of 640dp: in the default test window, shorter than any phone, the header would scroll.
    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun switchingBluetoothOffWhileOnShowsTheWarningAndItCanBeTurnedOnAgain() {
        switchBluetooth(on = true)
        show()
        pressTurnOn()
        val turnedOn = session.status.value

        switchBluetooth(on = false)
        composeRule.onNodeWithText("no funciona hasta que lo actives", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Activar el Bluetooth").assertIsDisplayed().performClick()
        val request = nextBluetoothRequest()
        switchBluetooth(on = true)
        answer(request, Activity.RESULT_OK)

        composeRule.onNodeWithText("no funciona hasta que lo actives", substring = true).assertDoesNotExist()
        assertSame(turnedOn, session.status.value)
    }

    @Test
    fun onceBluetoothIsOffThereIsNothingLeftToSuggestTurningOff() {
        session.noteBluetoothTurnedOnForTheMesh()
        switchBluetooth(on = false)

        show()

        assertFalse(session.wasBluetoothTurnedOnForTheMesh.value)
    }

    @Test
    @Config(sdk = [26])
    fun upToAndroid11TheLocationSwitchedOffIsShownUntilItComesOn() {
        switchLocation(on = false)
        show()

        composeRule.onNodeWithText("La ubicación del móvil está desactivada", substring = true).performScrollTo()
        composeRule.onNodeWithText("Ajustes de ubicación").performScrollTo().performClick()
        assertEquals(Settings.ACTION_LOCATION_SOURCE_SETTINGS, activity().nextStartedActivity.action)
        switchLocation(on = true)

        composeRule.onNodeWithText("La ubicación del móvil está desactivada", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36])
    fun fromAndroid12TheLocationDoesNotMatter() {
        switchLocation(on = false)

        show()

        composeRule.onNodeWithText("La ubicación del móvil está desactivada", substring = true).assertDoesNotExist()
    }

    private fun show() {
        composeRule.setContent { MeshRoute(session) }
    }

    private fun pressTurnOn() {
        composeRule.onNodeWithText("Encender").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun activity(): ShadowActivity = shadowOf(composeRule.activity)

    private fun nextBluetoothRequest(): Intent {
        val request = activity().nextStartedActivityForResult.intent
        assertEquals(BluetoothAdapter.ACTION_REQUEST_ENABLE, request.action)
        return request
    }

    private fun answer(
        request: Intent,
        resultCode: Int,
    ) {
        composeRule.runOnUiThread { activity().receiveResult(request, resultCode, null) }
        composeRule.waitForIdle()
    }

    /** Switches the location as the quick settings would, with the broadcast the system sends. */
    private fun switchLocation(on: Boolean) {
        shadowOf(application.getSystemService(LocationManager::class.java)).setLocationEnabled(on)
        application.sendBroadcast(Intent(LocationManager.MODE_CHANGED_ACTION))
        composeRule.waitForIdle()
    }

    /** Switches Bluetooth as the quick settings would, with the broadcast the system sends. */
    private fun switchBluetooth(on: Boolean) {
        val adapter = application.getSystemService(BluetoothManager::class.java).adapter
        shadowOf(adapter).setEnabled(on)
        application.sendBroadcast(Intent(BluetoothAdapter.ACTION_STATE_CHANGED))
        composeRule.waitForIdle()
    }
}
