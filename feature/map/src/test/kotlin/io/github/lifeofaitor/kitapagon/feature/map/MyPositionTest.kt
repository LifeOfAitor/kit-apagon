package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyPositionTest {
    @Test
    fun theFirstReadingIsAlwaysShown() {
        assertTrue(reading(accuracyMeters = 900f, atMillis = 0).replaces(null))
    }

    @Test
    fun aNewerReadingAsPreciseOrMoreTakesThePlaceOfTheShownOne() {
        val shown = reading(accuracyMeters = 20f, atMillis = 1_000)

        assertTrue(reading(accuracyMeters = 20f, atMillis = 2_000).replaces(shown))
        assertTrue(reading(accuracyMeters = 5f, atMillis = 2_000).replaces(shown))
    }

    @Test
    fun aLessPreciseReadingWaitsUntilTheShownOneIsOutdated() {
        val gps = reading(accuracyMeters = 8f, atMillis = 1_000)

        assertFalse(reading(accuracyMeters = 400f, atMillis = 11_000).replaces(gps))
        assertTrue(reading(accuracyMeters = 400f, atMillis = 11_001).replaces(gps))
    }

    @Test
    fun anOlderReadingNeverTakesThePlaceOfANewerOne() {
        val shown = reading(accuracyMeters = 50f, atMillis = 30_000)

        assertFalse(reading(accuracyMeters = 3f, atMillis = 1_000).replaces(shown))
    }

    private fun reading(
        accuracyMeters: Float,
        atMillis: Long,
    ) = MyPosition(GeographicPoint(latitude = 40.4168, longitude = -3.7038), accuracyMeters, atMillis)
}
