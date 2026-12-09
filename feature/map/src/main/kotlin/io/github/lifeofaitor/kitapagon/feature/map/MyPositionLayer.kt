package io.github.lifeofaitor.kitapagon.feature.map

import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The position of the phone on top of everything else: a dot and, around it, the circle where it may really be.
 * Drawn with an ordinary layer and no animation (decision 0025).
 */
internal object MyPositionLayer {
    private const val SOURCE_ID = "kit-apagon-my-position"
    private const val ACCURACY_LAYER_ID = "kit-apagon-my-position-accuracy"
    private const val DOT_LAYER_ID = "kit-apagon-my-position"
    private const val COLOR = "#0F5D9C"
    private const val ACCURACY_OPACITY = 0.2f
    private const val DOT_RADIUS = 7f
    private const val DOT_OUTLINE_WIDTH = 3f

    // Enough corners for the circle to look round at any zoom.
    private const val CIRCLE_CORNERS = 48
    private const val METERS_PER_DEGREE_OF_LATITUDE = 111_320.0

    // Keeps the circle finite at the poles, where a degree of longitude shrinks to nothing.
    private const val SMALLEST_LONGITUDE_SCALE = 0.01

    fun addTo(
        style: Style,
        position: MyPosition?,
    ) {
        style.addSource(GeoJsonSource(SOURCE_ID, featureCollectionOf(position)))
        style.addLayer(
            FillLayer(ACCURACY_LAYER_ID, SOURCE_ID)
                .withFilter(Expression.eq(Expression.geometryType(), "Polygon"))
                .withProperties(PropertyFactory.fillColor(COLOR), PropertyFactory.fillOpacity(ACCURACY_OPACITY)),
        )
        style.addLayer(
            CircleLayer(DOT_LAYER_ID, SOURCE_ID)
                .withFilter(Expression.eq(Expression.geometryType(), "Point"))
                .withProperties(
                    PropertyFactory.circleColor(COLOR),
                    PropertyFactory.circleRadius(DOT_RADIUS),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(DOT_OUTLINE_WIDTH),
                ),
        )
    }

    fun show(
        style: Style,
        position: MyPosition?,
    ) {
        style.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(featureCollectionOf(position))
    }

    fun featureCollectionOf(position: MyPosition?): FeatureCollection =
        FeatureCollection.fromFeatures(
            position
                ?.let {
                    listOf(
                        Feature.fromGeometry(Polygon.fromLngLats(listOf(accuracyCircleOf(it)))),
                        Feature.fromGeometry(Point.fromLngLat(it.point.longitude, it.point.latitude)),
                    )
                }.orEmpty(),
        )

    /** A closed ring of points [MyPosition.accuracyMeters] away from the position, in every direction. */
    fun accuracyCircleOf(position: MyPosition): List<Point> {
        val latitudeDegrees = position.accuracyMeters / METERS_PER_DEGREE_OF_LATITUDE
        val longitudeScale = cos(Math.toRadians(position.point.latitude)).coerceAtLeast(SMALLEST_LONGITUDE_SCALE)
        val longitudeDegrees = latitudeDegrees / longitudeScale
        val corners =
            (0 until CIRCLE_CORNERS).map { corner ->
                val angle = 2 * PI * corner / CIRCLE_CORNERS
                Point.fromLngLat(
                    position.point.longitude + longitudeDegrees * sin(angle),
                    position.point.latitude + latitudeDegrees * cos(angle),
                )
            }
        return corners + corners.first()
    }
}
