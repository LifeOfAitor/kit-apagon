package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals

class LowBatteryTurnOffTest {
    private fun readings(vararg battery: Pair<Int, Boolean>): List<Boolean> {
        val turnOff = LowBatteryTurnOff()
        return battery.map { (percent, isCharging) -> turnOff.shouldTurnOff(percent, isCharging) }
    }

    @Test
    fun itTurnsTheMeshOffOnceWhenTheBatteryDropsToFifteenPerCent() {
        assertEquals(listOf(false, true, false, false), readings(16 to false, 15 to false, 14 to false, 5 to false))
    }

    @Test
    fun turnedOnWithLittleBatteryItNeverTurnsTheMeshOff() {
        assertEquals(listOf(false, false), readings(15 to false, 3 to false))
    }

    @Test
    fun unpluggingTheChargerWithLittleBatteryTurnsTheMeshOff() {
        assertEquals(listOf(false, true), readings(10 to true, 10 to false))
    }

    @Test
    fun whileChargingItNeverTurnsTheMeshOff() {
        assertEquals(listOf(false, false), readings(20 to true, 1 to true))
    }

    @Test
    fun afterChargingAboveFifteenPerCentItCanTurnTheMeshOffAgain() {
        assertEquals(listOf(false, true, false, true), readings(16 to false, 15 to false, 40 to false, 15 to false))
    }
}
