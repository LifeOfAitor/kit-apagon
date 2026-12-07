package io.github.lifeofaitor.kitapagon.feature.mesh

/**
 * Where turning the mesh on stands. The permissions are asked for first and then, if it is off, Bluetooth; the mesh
 * starts only once both are granted. The last refusal is kept, so the screen can say what is missing.
 */
enum class TurnOnProgress {
    /** Nothing pending, and the last request was not refused. */
    IDLE,

    /** Bluetooth is being asked for, and the mesh starts as soon as the person turns it on. */
    WAITING_FOR_BLUETOOTH,

    PERMISSION_DENIED,

    BLUETOOTH_REFUSED,
}

/** What the screen does after an answer of the system. */
internal enum class TurnOnStep {
    NOTHING,
    ASK_FOR_BLUETOOTH,
    START_THE_MESH,
}

internal data class TurnOnOutcome(
    val progress: TurnOnProgress,
    val step: TurnOnStep = TurnOnStep.NOTHING,
)

/** Each answer of the system turned into the next progress and what to do, without Android so it is tested alone. */
internal object MeshTurnOn {
    fun afterPermissions(
        granted: Boolean,
        isBluetoothOn: Boolean,
    ): TurnOnOutcome =
        when {
            !granted -> TurnOnOutcome(TurnOnProgress.PERMISSION_DENIED)
            isBluetoothOn -> TurnOnOutcome(TurnOnProgress.IDLE, TurnOnStep.START_THE_MESH)
            else -> TurnOnOutcome(TurnOnProgress.WAITING_FOR_BLUETOOTH, TurnOnStep.ASK_FOR_BLUETOOTH)
        }

    fun afterBluetoothRequest(
        progress: TurnOnProgress,
        turnedOn: Boolean,
    ): TurnOnOutcome =
        when {
            !turnedOn -> {
                TurnOnOutcome(TurnOnProgress.BLUETOOTH_REFUSED)
            }

            progress == TurnOnProgress.WAITING_FOR_BLUETOOTH -> {
                TurnOnOutcome(
                    TurnOnProgress.IDLE,
                    TurnOnStep.START_THE_MESH,
                )
            }

            else -> {
                TurnOnOutcome(TurnOnProgress.IDLE)
            }
        }

    // The system tells that Bluetooth came on before it answers the request, so a pending start keeps waiting for it.
    fun afterBluetoothCameOn(progress: TurnOnProgress): TurnOnProgress =
        if (progress == TurnOnProgress.BLUETOOTH_REFUSED) TurnOnProgress.IDLE else progress
}
