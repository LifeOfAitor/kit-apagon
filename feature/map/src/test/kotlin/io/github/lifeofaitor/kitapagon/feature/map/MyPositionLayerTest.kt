package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class MyPositionLayerTest {
    private val position = MyPosition(GeographicPoint(latitude = 40.4168, longitude = -3.7038), 25f, 0)

    @Test
    fun drawsNothingWithoutAPosition() {
        assertTrue(MyPositionLayer.featureCollectionOf(null).features()!!.isEmpty())
    }

    @Test
    fun drawsTheDotAtThePositionAndTheCircleAroundIt() {
        val geometries = MyPositionLayer.featureCollectionOf(position).features()!!.map { it.geometry() }

        val dot = geometries.filterIsInstance<Point>().single()
        assertEquals(position.point.latitude, dot.latitude(), 0.0)
        assertEquals(position.point.longitude, dot.longitude(), 0.0)
        assertEquals(1, geometries.filterIsInstance<Polygon>().size)
    }

    @Test
    fun theCircleIsClosedAndAsWideAsTheMarginOfError() {
        val circle = MyPositionLayer.accuracyCircleOf(position)

        assertEquals(circle.first(), circle.last())
        circle.forEach { corner ->
            assertEquals(position.accuracyMeters.toDouble(), metersBetween(position.point, corner), 0.5)
        }
    }

    // Haversine distance, independent from the way the circle is built.
    private fun metersBetween(
        from: GeographicPoint,
        to: Point,
    ): Double {
        val latitudeChange = Math.toRadians(to.latitude() - from.latitude)
        val longitudeChange = Math.toRadians(to.longitude() - from.longitude)
        val haversine =
            sin(latitudeChange / 2).pow(2) +
                cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(to.latitude())) *
                sin(longitudeChange / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(haversine))
    }

    private companion object {
        const val EARTH_RADIUS_METERS = 6_371_008.8
    }
}
