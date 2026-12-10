package io.github.lifeofaitor.kitapagon.core.packageformat

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeographicBoundsTest {
    @Test
    fun acceptsARectangleInsideTheWorld() {
        assertTrue(GeographicBounds(west = -1.9, south = 43.2, east = -1.6, north = 43.4).isValid)
    }

    @Test
    fun rejectsLongitudesOutsideTheWorld() {
        assertFalse(GeographicBounds(west = -181.0, south = 0.0, east = 0.0, north = 1.0).isValid)
        assertFalse(GeographicBounds(west = 0.0, south = 0.0, east = 181.0, north = 1.0).isValid)
    }

    @Test
    fun rejectsLatitudesOutsideTheWorld() {
        assertFalse(GeographicBounds(west = 0.0, south = -91.0, east = 1.0, north = 1.0).isValid)
        assertFalse(GeographicBounds(west = 0.0, south = 0.0, east = 1.0, north = 91.0).isValid)
    }

    @Test
    fun rejectsEmptyOrInvertedRectangles() {
        assertFalse(GeographicBounds(west = 1.0, south = 0.0, east = 1.0, north = 1.0).isValid)
        assertFalse(GeographicBounds(west = 0.0, south = 1.0, east = 1.0, north = 0.0).isValid)
    }

    @Test
    fun containsThePointsInsideItAndOnItsEdge() {
        val area = GeographicBounds(west = -1.9, south = 43.2, east = -1.6, north = 43.4)

        assertTrue(GeographicPoint(latitude = 43.3, longitude = -1.8) in area)
        assertTrue(GeographicPoint(latitude = 43.2, longitude = -1.6) in area)
    }

    @Test
    fun leavesOutThePointsBeyondAnySide() {
        val area = GeographicBounds(west = -1.9, south = 43.2, east = -1.6, north = 43.4)

        assertFalse(GeographicPoint(latitude = 43.5, longitude = -1.8) in area)
        assertFalse(GeographicPoint(latitude = 43.1, longitude = -1.8) in area)
        assertFalse(GeographicPoint(latitude = 43.3, longitude = -2.0) in area)
        assertFalse(GeographicPoint(latitude = 43.3, longitude = -1.5) in area)
    }
}
