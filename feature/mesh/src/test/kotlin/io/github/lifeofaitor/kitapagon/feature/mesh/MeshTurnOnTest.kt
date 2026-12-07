package io.github.lifeofaitor.kitapagon.feature.mesh

import org.junit.Assert.assertEquals
import org.junit.Test

class MeshTurnOnTest {
    @Test
    fun withThePermissionsAndBluetoothOnTheMeshStartsAtOnce() {
        assertEquals(
            TurnOnOutcome(TurnOnProgress.IDLE, TurnOnStep.START_THE_MESH),
            MeshTurnOn.afterPermissions(granted = true, isBluetoothOn = true),
        )
    }

    @Test
    fun withBluetoothOffItIsAskedForFirstAndTheMeshWaits() {
        val asked = MeshTurnOn.afterPermissions(granted = true, isBluetoothOn = false)
        assertEquals(TurnOnOutcome(TurnOnProgress.WAITING_FOR_BLUETOOTH, TurnOnStep.ASK_FOR_BLUETOOTH), asked)

        assertEquals(
            TurnOnOutcome(TurnOnProgress.IDLE, TurnOnStep.START_THE_MESH),
            MeshTurnOn.afterBluetoothRequest(asked.progress, turnedOn = true),
        )
    }

    @Test
    fun aDeniedPermissionAsksForNothingElse() {
        listOf(true, false).forEach { isBluetoothOn ->
            assertEquals(
                TurnOnOutcome(TurnOnProgress.PERMISSION_DENIED),
                MeshTurnOn.afterPermissions(granted = false, isBluetoothOn = isBluetoothOn),
            )
        }
    }

    @Test
    fun aRefusedBluetoothLeavesTheMeshOffAndIsRemembered() {
        assertEquals(
            TurnOnOutcome(TurnOnProgress.BLUETOOTH_REFUSED),
            MeshTurnOn.afterBluetoothRequest(TurnOnProgress.WAITING_FOR_BLUETOOTH, turnedOn = false),
        )
    }

    @Test
    fun bluetoothAskedForAgainWhileOnDoesNotStartTheMeshTwice() {
        assertEquals(TurnOnOutcome(TurnOnProgress.IDLE), MeshTurnOn.afterBluetoothRequest(TurnOnProgress.IDLE, true))
        assertEquals(
            TurnOnOutcome(TurnOnProgress.BLUETOOTH_REFUSED),
            MeshTurnOn.afterBluetoothRequest(TurnOnProgress.IDLE, turnedOn = false),
        )
    }

    @Test
    fun bluetoothTurnedOnElsewhereClearsTheRefusalButNotAPendingStart() {
        assertEquals(TurnOnProgress.IDLE, MeshTurnOn.afterBluetoothCameOn(TurnOnProgress.BLUETOOTH_REFUSED))
        assertEquals(
            TurnOnProgress.WAITING_FOR_BLUETOOTH,
            MeshTurnOn.afterBluetoothCameOn(TurnOnProgress.WAITING_FOR_BLUETOOTH),
        )
        assertEquals(
            TurnOnProgress.PERMISSION_DENIED,
            MeshTurnOn.afterBluetoothCameOn(TurnOnProgress.PERMISSION_DENIED),
        )
    }
}
