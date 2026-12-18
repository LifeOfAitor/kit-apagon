package io.github.lifeofaitor.kitapagon.feature.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MeshSessionTest {
    @Test
    fun startsOffAndTurningOnCreatesANewIdentityEachTime() {
        val session = MeshSession()
        assertEquals(MeshStatus.Off(), session.status.value)

        session.turnOn("  Ana ")
        val first = session.status.value as MeshStatus.On
        session.turnOff()
        session.turnOn("Ana")
        val second = session.status.value as MeshStatus.On

        assertEquals("Ana", first.nickname)
        assertNotEquals(first.identity.peerId, second.identity.peerId)
    }

    @Test
    fun turningOffForgetsTheIdentity() {
        val session = MeshSession()
        session.turnOn("Ana")

        session.turnOff()

        assertEquals(MeshStatus.Off(), session.status.value)
    }

    @Test
    fun remembersThatTheMeshTurnedBluetoothOnAfterTheMeshIsOffUntilBluetoothIsOff() {
        val session = MeshSession()
        assertFalse(session.wasBluetoothTurnedOnForTheMesh.value)

        session.noteBluetoothTurnedOnForTheMesh()
        session.turnOn("Ana")
        session.turnOff()
        val afterTurningOff = session.wasBluetoothTurnedOnForTheMesh.value
        session.noteBluetoothOff()

        assertTrue(afterTurningOff)
        assertFalse(session.wasBluetoothTurnedOnForTheMesh.value)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesANicknameThatIsNotValid() {
        MeshSession().turnOn("   ")
    }

    @Test
    fun aNicknameIsNeitherEmptyNorLongerThanAnAnnouncementAllows() {
        assertTrue(MeshNicknames.isValid("Vecino 4821"))
        assertTrue(MeshNicknames.isValid("a".repeat(29)))
        assertFalse(MeshNicknames.isValid("a".repeat(30)))
        assertFalse(MeshNicknames.isValid("ñ".repeat(15)))
        assertFalse(MeshNicknames.isValid(" "))
    }

    @Test
    fun theSuggestedNumberHasFourDigits() {
        val random = Random(1)

        repeat(100) { assertTrue(MeshNicknames.suggestionNumber(random) in 1000..9999) }
    }

    @Test
    fun asksForNearbyDevicesFromAndroid12AndForTheLocationBefore() {
        assertEquals(listOf("android.permission.ACCESS_FINE_LOCATION"), MeshPermissions.required(26))
        assertEquals(listOf("android.permission.ACCESS_FINE_LOCATION"), MeshPermissions.required(30))
        assertEquals(
            listOf(
                "android.permission.BLUETOOTH_SCAN",
                "android.permission.BLUETOOTH_ADVERTISE",
                "android.permission.BLUETOOTH_CONNECT",
            ),
            MeshPermissions.required(31),
        )
    }

    @Test
    fun asksForNotificationsOnlyFromAndroid13() {
        assertEquals(emptyList<String>(), MeshPermissions.optional(32))
        assertEquals(listOf("android.permission.POST_NOTIFICATIONS"), MeshPermissions.optional(33))
    }

    @Test
    fun explainsTheLocationUpToAndroid11AndTheOpenAppOnAndroid10And11() {
        assertEquals(listOf(true, true, true, false), listOf(26, 29, 30, 31).map(MeshPermissions::asksForLocation))
        assertEquals(
            listOf(false, true, true, false),
            listOf(28, 29, 30, 31).map(MeshPermissions::searchesOnlyWithTheAppOpen),
        )
    }

    @Test
    fun keepsWhatTheRadioReportsOnlyWhileOnAndForgetsItWhenTurnedOff() {
        val session = MeshSession()
        val message = PublicMessage(PeerId.of(ByteArray(8) { 1 }), "Luis", "Hola", 0)
        session.radioListener.onNearbyPhones(listOf("Luis"))

        session.turnOn("Ana")
        session.radioListener.onNearbyPhones(listOf("Luis"))
        session.radioListener.onPublicMessage(message)
        val whileOn = session.nearbyPhones.value to session.publicMessages.value.map { it.text }
        session.turnOff()
        session.radioListener.onPublicMessage(message)

        assertEquals(listOf("Luis") to listOf("Hola"), whileOn)
        assertEquals(emptyList<String>(), session.nearbyPhones.value)
        assertEquals(emptyList<PublicMessage>(), session.publicMessages.value)
    }

    @Test
    fun saysTheMeshClosedWithTheAppUntilItIsTurnedOnAgain() {
        val session = MeshSession()

        session.noteClosedWithTheApp()
        val afterTheNote = session.status.value
        session.turnOn("Ana")
        session.turnOff()

        assertEquals(MeshStatus.Off(OffReason.CLOSED_WITH_THE_APP), afterTheNote)
        assertEquals(MeshStatus.Off(), session.status.value)
    }

    @Test
    fun turningOffForLowBatterySaysWhyAndForgetsTheSession() {
        val session = MeshSession().apply { turnOn("Ana") }

        session.turnOffForLowBattery()

        assertEquals(MeshStatus.Off(OffReason.LOW_BATTERY), session.status.value)
        session.turnOn("Ana")
        session.turnOff()
        assertEquals(MeshStatus.Off(), session.status.value)
    }

    @Test
    fun saysNothingAboutAnEarlierProcessOnceTheMeshIsOn() {
        val session = MeshSession().apply { turnOn("Ana") }

        session.noteClosedWithTheApp()

        assertTrue(session.status.value is MeshStatus.On)
    }

    @Test
    fun keepsTheAdvertisingFailureOnlyWhileOnAndForgetsItWhenTurnedOff() {
        val session = MeshSession()
        session.radioListener.onAdvertisingFailing(true)
        val whileOff = session.isAdvertisingFailing.value

        session.turnOn("Ana")
        session.radioListener.onAdvertisingFailing(true)
        val whileOn = session.isAdvertisingFailing.value
        session.turnOff()

        assertFalse(whileOff)
        assertTrue(whileOn)
        assertFalse(session.isAdvertisingFailing.value)
    }

    // An unconfined test dispatcher is still marked experimental; it lets the radio listen before anything is sent.
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theMessagesWrittenReachTheRadioOnlyWhileARadioListens() =
        runTest {
            val session = MeshSession()
            session.sendPublicMessage("Nadie lo oye")

            val sent = mutableListOf<String>()
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler),
            ) { session.messagesToSend.collect(sent::add) }
            session.sendPublicMessage("Hola")

            assertEquals(listOf("Hola"), sent)
        }

    @Test
    fun keepsOnlyTheLastTwoHundredMessages() {
        val session = MeshSession().apply { turnOn("Ana") }

        repeat(201) { session.radioListener.onPublicMessage(PublicMessage(PeerId.of(ByteArray(8)), "Luis", "$it", 0)) }

        assertEquals(200, session.publicMessages.value.size)
        assertEquals(
            "1",
            session.publicMessages.value
                .first()
                .text,
        )
    }
}
