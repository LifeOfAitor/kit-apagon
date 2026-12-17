package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RadioProfileTest {
    private fun profile(
        battery: Int = 80,
        charging: Boolean = false,
        open: Boolean = true,
        links: Boolean = false,
    ) = RadioProfile.of(RadioConditions(battery, charging, open, links))

    @Test
    fun withTheAppOpenAndNormalBatteryItSearchesEightSecondsOfEachTenAndAnnouncesEachHalfMinute() {
        assertEquals(RadioProfile(RadioMode.BALANCED, 8_000, 2_000, 30_000), profile())
    }

    @Test
    fun whileChargingWithTheAppOpenItSearchesAllTheTime() {
        val charging = profile(battery = 5, charging = true)

        assertEquals(RadioMode.PERFORMANCE, charging.mode)
        assertTrue(charging.scansContinuously)
        assertEquals(30_000, charging.announceIntervalMillis)
    }

    @Test
    fun withLowOrCriticalBatteryItSearchesLess() {
        assertEquals(RadioProfile(RadioMode.POWER_SAVER, 2_000, 28_000, 60_000), profile(battery = 20))
        assertEquals(RadioProfile(RadioMode.ULTRA_LOW_POWER, 1_000, 29_000, 120_000), profile(battery = 10))
        assertEquals(RadioMode.BALANCED, profile(battery = 21).mode)
    }

    @Test
    fun inTheBackgroundWithLinksItSearchesOneSecondEachHalfMinute() {
        assertEquals(RadioProfile(RadioMode.POWER_SAVER, 1_000, 29_000, 60_000), profile(open = false, links = true))
    }

    @Test
    fun inTheBackgroundWithoutLinksItNeverStopsSearchingWhateverTheBattery() {
        val alone = listOf(80, 15, 5).map { profile(battery = it, open = false) }

        assertTrue(alone.all { it.scansContinuously })
        assertEquals(
            listOf(RadioMode.POWER_SAVER, RadioMode.POWER_SAVER, RadioMode.ULTRA_LOW_POWER),
            alone.map { it.mode },
        )
    }

    @Test
    fun inTheBackgroundChargingChangesNothingAndLowBatteryAnnouncesLessOften() {
        assertEquals(profile(open = false), profile(open = false, charging = true))
        assertEquals(120_000, profile(battery = 15, open = false).announceIntervalMillis)
        val critical = profile(battery = 5, open = false)
        assertEquals(RadioMode.ULTRA_LOW_POWER, critical.mode)
        assertEquals(300_000, critical.announceIntervalMillis)
    }

    @Test
    fun aWeakerSignalIsAcceptedOnlyWhenTheRadioWorksHarder() {
        assertEquals(
            listOf(-95, -85, -75, -65),
            listOf(RadioMode.PERFORMANCE, RadioMode.BALANCED, RadioMode.POWER_SAVER, RadioMode.ULTRA_LOW_POWER)
                .map { it.minimumSignalDbm },
        )
        assertEquals(8, profile().maxConnections)
    }
}
