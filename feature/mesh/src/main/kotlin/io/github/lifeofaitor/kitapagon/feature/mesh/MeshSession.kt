package io.github.lifeofaitor.kitapagon.feature.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.MeshIdentity
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import io.github.lifeofaitor.kitapagon.feature.mesh.radio.MeshRadioListener
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/** Whether the mesh is on, and as whom. */
sealed interface MeshStatus {
    /** Off. [reason] says why, when it was not the person who turned it off; it lasts until it is turned on again. */
    data class Off(
        val reason: OffReason? = null,
    ) : MeshStatus

    class On internal constructor(
        internal val identity: MeshIdentity,
    ) : MeshStatus {
        val nickname: String get() = identity.nickname
    }
}

/** Why the mesh is off without the person turning it off. */
enum class OffReason {
    /** An earlier process closed with the mesh on, because Android, a failure or the person closed the app. */
    CLOSED_WITH_THE_APP,

    /** The battery dropped to the level of [io.github.lifeofaitor.kitapagon.core.mesh.LowBatteryTurnOff]. */
    LOW_BATTERY,
}

/**
 * The mesh of this process. It starts off; turning it on creates a new identity that lives only in memory, and
 * turning it off forgets it, so neither the identity nor the messages are ever written to the phone (decision 0020).
 */
class MeshSession {
    private val currentStatus = MutableStateFlow<MeshStatus>(MeshStatus.Off())
    val status: StateFlow<MeshStatus> = currentStatus.asStateFlow()

    fun turnOn(nickname: String) {
        require(MeshNicknames.isValid(nickname)) { "Invalid nickname." }
        currentStatus.value = MeshStatus.On(MeshIdentity.create(nickname.trim()))
    }

    fun turnOff() = turnOff(reason = null)

    fun turnOffForLowBattery() = turnOff(OffReason.LOW_BATTERY)

    private fun turnOff(reason: OffReason?) {
        currentStatus.value = MeshStatus.Off(reason)
        nearby.value = emptyList()
        messages.value = emptyList()
        advertisingFailing.value = false
    }

    /** An earlier process closed with the mesh on; it says nothing if the mesh was turned on meanwhile. */
    fun noteClosedWithTheApp() {
        currentStatus.compareAndSet(MeshStatus.Off(), MeshStatus.Off(OffReason.CLOSED_WITH_THE_APP))
    }

    private val nearby = MutableStateFlow<List<String>>(emptyList())

    /** The nicknames of the phones heard from in the last 3 minutes, while the mesh is on. */
    val nearbyPhones: StateFlow<List<String>> = nearby.asStateFlow()

    private val messages = MutableStateFlow<List<PublicMessage>>(emptyList())

    /** The public messages of this session, oldest first. They live only in memory (decision 0020). */
    val publicMessages: StateFlow<List<PublicMessage>> = messages.asStateFlow()

    private val advertisingFailing = MutableStateFlow(false)

    /** Whether this phone keeps failing to advertise while the mesh is on: it finds others, but they cannot find it. */
    val isAdvertisingFailing: StateFlow<Boolean> = advertisingFailing.asStateFlow()

    private val appOpen = MutableStateFlow(false)

    /** Whether a screen of the app is shown: the radio searches more then, and only then on Android 10 and 11. */
    val isAppOpen: StateFlow<Boolean> = appOpen.asStateFlow()

    fun setAppOpen(isOpen: Boolean) {
        appOpen.value = isOpen
    }

    private val outgoing =
        MutableSharedFlow<String>(
            extraBufferCapacity = MAX_PENDING_MESSAGES,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    /**
     * The messages written on the screen, for the radio of the service. With no radio listening, because the mesh is
     * off or waits for Bluetooth, they are dropped: nobody could hear them.
     */
    internal val messagesToSend: SharedFlow<String> = outgoing.asSharedFlow()

    fun sendPublicMessage(text: String) {
        outgoing.tryEmit(text)
    }

    // The radio stops on its own thread, so anything it reports after the mesh was turned off is ignored.
    internal val radioListener =
        object : MeshRadioListener {
            override fun onNearbyPhones(nicknames: List<String>) {
                if (currentStatus.value is MeshStatus.On) nearby.value = nicknames
            }

            override fun onPublicMessage(message: PublicMessage) {
                if (currentStatus.value is MeshStatus.On) messages.update { (it + message).takeLast(MAX_MESSAGES) }
            }

            override fun onAdvertisingFailing(isFailing: Boolean) {
                if (currentStatus.value is MeshStatus.On) advertisingFailing.value = isFailing
            }
        }

    private val bluetoothTurnedOnForTheMesh = MutableStateFlow(false)

    /**
     * Whether the mesh asked to turn Bluetooth on and it is still on. It outlives the mesh being turned off, also
     * from the notification, so the screen can suggest turning Bluetooth off when the mesh no longer needs it.
     */
    val wasBluetoothTurnedOnForTheMesh: StateFlow<Boolean> = bluetoothTurnedOnForTheMesh.asStateFlow()

    fun noteBluetoothTurnedOnForTheMesh() {
        bluetoothTurnedOnForTheMesh.value = true
    }

    fun noteBluetoothOff() {
        bluetoothTurnedOnForTheMesh.value = false
    }

    private companion object {
        // Enough to follow what happens nearby while keeping a modest phone's memory in check.
        const val MAX_MESSAGES = 200

        // Written by hand, so a handful waits at most until the radio takes them.
        const val MAX_PENDING_MESSAGES = 8
    }
}

/** Lets the Android service, which the system creates, find the session of the process. */
interface MeshSessionProvider {
    val meshSession: MeshSession
}

/** The nickname shown to nearby phones: never empty, and short enough for an announcement BitChat accepts. */
object MeshNicknames {
    private const val SUGGESTION_DIGITS = 9000
    private const val SUGGESTION_START = 1000

    fun isValid(nickname: String): Boolean {
        val trimmed = nickname.trim()
        return trimmed.isNotEmpty() && trimmed.toByteArray(Charsets.UTF_8).size <= MeshIdentity.MAX_NICKNAME_BYTES
    }

    /** A different suggestion each time, so nobody is recognised by keeping the default. */
    fun suggestionNumber(random: Random = Random.Default): Int = SUGGESTION_START + random.nextInt(SUGGESTION_DIGITS)
}
