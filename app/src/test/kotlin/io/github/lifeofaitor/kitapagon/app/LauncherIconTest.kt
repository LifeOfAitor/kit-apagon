package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.VectorDrawable
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.hypot

/** The icon of the app, a lighthouse, as launchers from Android 8 onwards draw it (decision 0024). */
@RunWith(AndroidJUnit4::class)
class LauncherIconTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theIconHasALighthouseInFrontOfAPlainBackground() {
        val icon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable

        assertTrue(icon.background is ColorDrawable)
        assertTrue(icon.foreground is VectorDrawable)
    }

    // Android 13 draws the icons in the colours of the wallpaper when the person asks for it. Only on the target
    // version: minSdk would run it on every Android from 13 that Robolectric knows, downloading each one.
    @Test
    @Config(sdk = [36])
    fun fromAndroid13TheIconHasAMonochromeLayer() {
        val icon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable

        assertNotNull(icon.monochrome)
    }

    // Each launcher cuts the icon with its own shape; only the circle of 66dp in the middle is always shown. The
    // beams reach the edges on purpose.
    @Test
    fun theLighthouseFitsInTheCircleEveryLauncherShows() {
        listOf("ic_launcher_foreground", "ic_launcher_monochrome").forEach { name ->
            // Tests run from the folder of the module.
            val drawing = File("src/main/res/drawable/$name.xml").readText()
            val lighthouse =
                PATH
                    .findAll(drawing)
                    .map { it.value }
                    .filterNot { it.contains(BEAMS) }
                    .toList()

            assertTrue(name, lighthouse.isNotEmpty())
            lighthouse.flatMap { pointsOf(PATH_DATA.find(it)!!.groupValues[1]) }.forEach { (x, y) ->
                assertTrue("($x, $y) of $name is outside", hypot(x - CENTER, y - CENTER) <= SAFE_RADIUS)
            }
        }
    }

    // The drawing uses only straight lines: M and L with absolute points, h and v relative to the last one.
    private fun pointsOf(pathData: String): List<Pair<Float, Float>> {
        val tokens = TOKEN.findAll(pathData).map { it.value }.toList()
        val points = mutableListOf<Pair<Float, Float>>()
        var command = 'M'
        var index = 0
        while (index < tokens.size) {
            val token = tokens[index++]
            if (token.first().isLetter()) {
                command = token.first()
                continue
            }
            val last = points.lastOrNull() ?: (0f to 0f)
            points +=
                when (command) {
                    'M', 'L' -> token.toFloat() to tokens[index++].toFloat()
                    'h' -> last.first + token.toFloat() to last.second
                    'v' -> last.first to last.second + token.toFloat()
                    else -> error("The test does not read the command $command of $pathData")
                }
        }
        return points
    }

    private companion object {
        const val CENTER = 54f
        const val SAFE_RADIUS = 33f
        const val BEAMS = "android:name=\"beams\""
        val PATH = Regex("""<path[^>]*/>""")
        val PATH_DATA = Regex("""android:pathData="([^"]*)"""")
        val TOKEN = Regex("""[A-Za-z]|-?\d+(?:\.\d+)?""")
    }
}
