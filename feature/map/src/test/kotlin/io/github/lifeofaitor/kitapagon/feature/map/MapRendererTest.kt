package io.github.lifeofaitor.kitapagon.feature.map

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The map draws with OpenGL ES, which phones from Android 8 have. Since MapLibre 12 the artifact named android-sdk
 * draws with Vulkan, which many cheap and old phones lack: on the Android 8 emulator the app closed as soon as the
 * map opened (decision 0010, 2026-12-07).
 */
class MapRendererTest {
    @Test
    fun theMapDrawsWithOpenGlEsAndNotWithVulkan() {
        assertNotNull(rendererClass("OpenGLRendererStrategy"))
        assertThrows(ClassNotFoundException::class.java) { rendererClass("VulkanRendererStrategy") }
    }

    // Loaded without initializing, so no native library is needed on the computer.
    private fun rendererClass(name: String): Class<*> =
        Class.forName("org.maplibre.android.maps.renderer.$name", false, javaClass.classLoader)
}
