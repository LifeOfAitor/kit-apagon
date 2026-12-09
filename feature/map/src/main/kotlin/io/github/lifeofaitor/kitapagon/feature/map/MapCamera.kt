package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

/**
 * Where the person left the camera of the map. Turning the phone or the return of the app after Android closed it
 * creates a new map, which starts from here instead of the whole municipality.
 */
internal data class MapCamera(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
    val bearing: Double,
    val tilt: Double,
) {
    fun toCameraPosition(): CameraPosition =
        CameraPosition
            .Builder()
            .target(LatLng(latitude, longitude))
            .zoom(zoom)
            .bearing(bearing)
            .tilt(tilt)
            .build()

    companion object {
        val Saver: Saver<MapCamera?, Any> =
            listSaver(
                save = { camera -> camera?.run { listOf(latitude, longitude, zoom, bearing, tilt) }.orEmpty() },
                // Read back in the order they are saved.
                restore = { values ->
                    values.takeIf { it.size == SAVED_VALUES }?.iterator()?.run {
                        MapCamera(next(), next(), next(), next(), next())
                    }
                },
            )

        fun of(position: CameraPosition): MapCamera? {
            val target = position.target ?: return null
            return MapCamera(target.latitude, target.longitude, position.zoom, position.bearing, position.tilt)
        }

        private const val SAVED_VALUES = 5
    }
}

// Only once the package is drawn: until then the camera is that of an empty map, not one the person left.
@Composable
internal fun RememberTheCamera(
    mapView: MapView,
    onCameraStopped: (MapCamera) -> Unit,
) {
    val currentOnCameraStopped by rememberUpdatedState(onCameraStopped)
    DisposableEffect(mapView) {
        var attachedMap: MapLibreMap? = null
        val listener =
            MapLibreMap.OnCameraIdleListener {
                val map = attachedMap ?: return@OnCameraIdleListener
                if (map.style?.isFullyLoaded == true) MapCamera.of(map.cameraPosition)?.let(currentOnCameraStopped)
            }
        mapView.getMapAsync { map ->
            map.addOnCameraIdleListener(listener)
            attachedMap = map
        }
        onDispose { attachedMap?.removeOnCameraIdleListener(listener) }
    }
}
