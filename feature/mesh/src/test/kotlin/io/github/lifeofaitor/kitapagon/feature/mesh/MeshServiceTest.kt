package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Application
import android.app.Notification
import android.content.Intent
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.LocaleList
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** An application that gives the service its session, as the real one does. */
class TestMeshApplication :
    Application(),
    MeshSessionProvider {
    override val meshSession = MeshSession()
}

@RunWith(AndroidJUnit4::class)
@Config(application = TestMeshApplication::class)
class MeshServiceTest {
    private val application = ApplicationProvider.getApplicationContext<TestMeshApplication>()

    @Test
    fun whileTheMeshIsOnItRunsInTheForegroundWithANotificationThatTurnsItOff() {
        application.meshSession.turnOn("Ana")

        val service =
            Robolectric
                .buildService(MeshService::class.java)
                .create()
                .startCommand(0, 1)
                .get()

        val notification = shadowOf(service).lastForegroundNotification
        assertNotNull(notification)
        assertEquals("Mensajes cerca está encendido", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(listOf("Apagar"), notification.actions.map { it.title.toString() })
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    // On a phone in French and Basque, although the libraries have texts in French (decision 0029).
    @Test
    fun theNotificationIsInTheLanguageOfTheScreens() {
        val resources = application.resources
        val configuration = Configuration(resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags("fr-FR,eu-ES"))
        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)
        application.meshSession.turnOn("Ana")

        val service =
            Robolectric
                .buildService(MeshService::class.java)
                .create()
                .startCommand(0, 1)
                .get()

        val notification = shadowOf(service).lastForegroundNotification
        assertEquals("Inguruko mezuak piztuta dago", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(listOf("Itzali"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun theTurnOffActionForgetsTheSessionAndStopsTheService() {
        application.meshSession.turnOn("Ana")
        val controller = Robolectric.buildService(MeshService::class.java).create().startCommand(0, 1)
        val turnOff =
            shadowOf(
                shadowOf(controller.get())
                    .lastForegroundNotification.actions
                    .single()
                    .actionIntent,
            ).savedIntent

        val turnedOff = Robolectric.buildService(MeshService::class.java, turnOff).create().startCommand(0, 1)

        assertEquals(MeshStatus.Off(), application.meshSession.status.value)
        assertTrue(shadowOf(turnedOff.get()).isStoppedBySelf)
    }

    @Test
    fun turnedOnWithLittleBatteryItStaysOnBecauseThePersonChoseIt() {
        setBattery(percent = 5, status = BatteryManager.BATTERY_STATUS_DISCHARGING)
        application.meshSession.turnOn("Ana")

        Robolectric.buildService(MeshService::class.java).create().startCommand(0, 1)
        setBattery(percent = 4, status = BatteryManager.BATTERY_STATUS_DISCHARGING)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(application.meshSession.status.value is MeshStatus.On)
    }

    @Test
    fun whenTheBatteryDropsToFifteenPerCentItTurnsItselfOff() {
        setBattery(percent = 16, status = BatteryManager.BATTERY_STATUS_DISCHARGING)
        application.meshSession.turnOn("Ana")
        Robolectric.buildService(MeshService::class.java).create().startCommand(0, 1)
        val onAtSixteen = application.meshSession.status.value

        setBattery(percent = 15, status = BatteryManager.BATTERY_STATUS_DISCHARGING)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(onAtSixteen is MeshStatus.On)
        assertEquals(MeshStatus.Off(OffReason.LOW_BATTERY), application.meshSession.status.value)
        assertEquals(MeshService::class.java.name, shadowOf(application).nextStoppedService.component?.className)
    }

    @Test
    fun whileChargingItStaysOnWithLittleBattery() {
        setBattery(percent = 5, status = BatteryManager.BATTERY_STATUS_CHARGING)
        application.meshSession.turnOn("Ana")

        Robolectric.buildService(MeshService::class.java).create().startCommand(0, 1)

        assertTrue(application.meshSession.status.value is MeshStatus.On)
    }

    // Android keeps the last battery broadcast, and a receiver gets it as soon as it registers.
    private fun setBattery(
        percent: Int,
        status: Int,
    ) {
        @Suppress("DEPRECATION")
        application.sendStickyBroadcast(
            Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_LEVEL, percent)
                .putExtra(BatteryManager.EXTRA_SCALE, 100)
                .putExtra(BatteryManager.EXTRA_STATUS, status),
        )
    }

    @Test
    fun ifTheMeshIsOffTheServiceStopsAtOnce() {
        val controller =
            Robolectric
                .buildService(MeshService::class.java, Intent(application, MeshService::class.java))
                .create()
                .startCommand(0, 1)

        assertTrue(shadowOf(controller.get()).isStoppedBySelf)
    }

    @Test
    fun startAndStopSendTheServiceIntents() {
        MeshService.start(application)
        MeshService.stop(application)

        assertEquals(MeshService::class.java.name, shadowOf(application).nextStartedService.component?.className)
        assertEquals(MeshService::class.java.name, shadowOf(application).nextStoppedService.component?.className)
    }
}
