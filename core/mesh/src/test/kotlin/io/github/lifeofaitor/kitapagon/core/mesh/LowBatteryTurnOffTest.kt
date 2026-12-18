package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals

class LowBatteryTurnOffTest {
    @Test
    fun itTurnsTheMeshOffFromFifteenPerCentDown() {
        assertEquals(
            listOf(false, true, true, true),
            listOf(16, 15, 5, 0).map { LowBatteryTurnOff.applies(it, isCharging = false) },
        )
    }

    @Test
    fun whileChargingItNeverTurnsTheMeshOff() {
        assertEquals(false, LowBatteryTurnOff.applies(batteryPercent = 1, isCharging = true))
    }
}
