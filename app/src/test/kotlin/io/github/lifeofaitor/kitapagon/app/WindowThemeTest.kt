package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.graphics.Color
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The window follows the light or dark mode of the phone: the web view of the Wikipedia asks it which one it is, and a
 * fixed dark window left the articles dark in light mode (decision 0024).
 */
@RunWith(AndroidJUnit4::class)
class WindowThemeTest {
    @Test
    @Config(qualifiers = "notnight")
    fun inLightModeTheWindowIsLight() {
        assertTrue(windowBackgroundLuminance() > HALF)
    }

    @Test
    @Config(qualifiers = "night")
    fun inDarkModeTheWindowIsDark() {
        assertTrue(windowBackgroundLuminance() < HALF)
    }

    private fun windowBackgroundLuminance(): Float {
        val themed = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_KitApagon)
        val attributes = themed.obtainStyledAttributes(intArrayOf(android.R.attr.colorBackground))
        val background = attributes.getColor(0, Color.MAGENTA)
        attributes.recycle()
        return (Color.red(background) + Color.green(background) + Color.blue(background)) / (3f * MAX_CHANNEL)
    }

    private companion object {
        const val HALF = 0.5f
        const val MAX_CHANNEL = 255
    }
}
