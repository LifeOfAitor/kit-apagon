package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.ui.theme.KitApagonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The window follows the light or dark mode of the phone: the web view of the Wikipedia asks it which one it is, and a
 * fixed dark window left the articles dark in light mode (decision 0024). It has the background of the screens, so the
 * app does not flash in another colour while it opens (decision 0030).
 */
@RunWith(AndroidJUnit4::class)
class WindowThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "notnight")
    fun inLightModeTheWindowIsLightLikeTheScreens() {
        assertTrue(screenBackground().luminance() > HALF)
        assertWindowLikeTheScreens()
    }

    @Test
    @Config(qualifiers = "night")
    fun inDarkModeTheWindowIsDarkLikeTheScreens() {
        assertTrue(screenBackground().luminance() < HALF)
        assertWindowLikeTheScreens()
    }

    private var background = Color.Unspecified

    private fun screenBackground(): Color {
        composeRule.setContent { KitApagonTheme { background = MaterialTheme.colorScheme.background } }
        composeRule.waitForIdle()
        return background
    }

    private fun assertWindowLikeTheScreens() {
        val themed = ContextThemeWrapper(ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_KitApagon)
        listOf(android.R.attr.windowBackground, android.R.attr.colorBackground).forEach { attribute ->
            val attributes = themed.obtainStyledAttributes(intArrayOf(attribute))
            assertEquals(background.toArgb(), attributes.getColor(0, 0))
            attributes.recycle()
        }
    }

    private companion object {
        const val HALF = 0.5f
    }
}
