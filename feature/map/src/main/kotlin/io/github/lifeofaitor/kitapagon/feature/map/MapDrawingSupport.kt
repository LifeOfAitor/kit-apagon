package io.github.lifeofaitor.kitapagon.feature.map

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt

/**
 * MapLibre draws with OpenGL ES 3.0, but Android only guarantees 2.0 and some cheap phones stop there.
 * On those phones MapLibre finds nothing to draw on and leaves the map blank without failing, so the
 * app has to ask the phone beforehand (docs/mediciones.md, 2026-12-07).
 */
internal object MapDrawingSupport {
    val isAvailable: Boolean by lazy { hasOpenGlEs3Configuration() }
}

private fun hasOpenGlEs3Configuration(): Boolean {
    val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    val version = IntArray(2)
    if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) return false
    // The display stays initialised on purpose: the whole app shares it, and terminating it could
    // break the drawing of the other screens on some older phones.
    val attributes = intArrayOf(EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_NONE)
    val configurations = arrayOfNulls<EGLConfig>(1)
    val configurationCount = IntArray(1)
    val succeeded =
        EGL14.eglChooseConfig(
            display,
            attributes,
            0,
            configurations,
            0,
            configurations.size,
            configurationCount,
            0,
        )
    return succeeded && configurationCount[0] > 0
}
