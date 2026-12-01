package io.github.lifeofaitor.kitapagon.feature.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.MeshIdentity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/** Whether the mesh is on, and as whom. */
sealed interface MeshStatus {
    data object Off : MeshStatus

    class On internal constructor(
        internal val identity: MeshIdentity,
    ) : MeshStatus {
        val nickname: String get() = identity.nickname
    }
}

/**
 * The mesh of this process. It starts off; turning it on creates a new identity that lives only in memory, and
 * turning it off forgets it, so nothing about it is ever written to the phone (decision 0020).
 */
class MeshSession {
    private val currentStatus = MutableStateFlow<MeshStatus>(MeshStatus.Off)
    val status: StateFlow<MeshStatus> = currentStatus.asStateFlow()

    fun turnOn(nickname: String) {
        require(MeshNicknames.isValid(nickname)) { "Invalid nickname." }
        currentStatus.value = MeshStatus.On(MeshIdentity.create(nickname.trim()))
    }

    fun turnOff() {
        currentStatus.value = MeshStatus.Off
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
