package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** The position of the phone to draw, and whether the map should move to it once. */
internal class MyPositionOnTheMap(
    val position: MyPosition?,
    val isCentreWanted: Boolean,
    val onCentred: () -> Unit,
)

/** Draws the position and moves the map to it once, when asked. */
@Composable
internal fun ShowMyPosition(
    mapView: MapView,
    myPosition: MyPositionOnTheMap,
) {
    val position = myPosition.position
    LaunchedEffect(mapView, position) {
        mapView.getMapAsync { map -> map.loadedStyle()?.let { style -> MyPositionLayer.show(style, position) } }
    }
    LaunchedEffect(mapView, myPosition.isCentreWanted, position != null) {
        if (!myPosition.isCentreWanted || position == null) return@LaunchedEffect
        mapView.getMapAsync { map ->
            if (map.loadedStyle() != null) {
                map.centreOn(position.point)
                myPosition.onCentred()
            }
        }
    }
}

// Before the style has loaded there is nothing to draw on, and moving the camera would be undone by the first view.
private fun MapLibreMap.loadedStyle(): Style? = style?.takeIf { it.isFullyLoaded }
