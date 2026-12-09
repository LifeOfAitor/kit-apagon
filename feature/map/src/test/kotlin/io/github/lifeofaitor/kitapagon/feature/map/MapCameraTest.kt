package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.runtime.saveable.SaverScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapCameraTest {
    private val anyValueCanBeSaved = SaverScope { true }

    @Test
    fun aCameraIsSavedAndComesBackTheSame() {
        val camera = MapCamera(latitude = 43.36, longitude = -1.79, zoom = 15.5, bearing = 30.0, tilt = 10.0)

        val saved = with(MapCamera.Saver) { anyValueCanBeSaved.save(camera) }

        assertEquals(camera, saved?.let(MapCamera.Saver::restore))
    }

    @Test
    fun beforeTheFirstStopThereIsNoCameraToSave() {
        val saved = with(MapCamera.Saver) { anyValueCanBeSaved.save(null) }

        assertNull(saved?.let(MapCamera.Saver::restore))
    }
}
