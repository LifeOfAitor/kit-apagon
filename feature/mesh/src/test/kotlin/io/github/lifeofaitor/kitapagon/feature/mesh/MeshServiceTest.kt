package io.github.lifeofaitor.kitapagon.feature.mesh

import android.app.Application
import android.app.Notification
import android.content.Intent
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
