package io.github.lifeofaitor.kitapagon.feature.map

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.toColorInt
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.max
import kotlin.math.min

/** Reads the styles the app carries: the names of the map are read in a hurry, outdoors or at night (decision 0030). */
@RunWith(AndroidJUnit4::class)
class MapStyleColorsTest {
    private val assets = ApplicationProvider.getApplicationContext<Context>().assets

    @Test
    fun everyNameOnTheMapReadsOverItsOutline() =
        MapTheme.entries.forEach { theme ->
            val labels = symbolPaintsOf(theme).filterValues { "text-halo-color" in it }
            assertTrue("$theme has ${labels.size} labels", labels.size > 10)
            labels.forEach { (layer, paint) ->
                val outline = coloursIn(paint, "text-halo-color").single()
                coloursIn(paint, "text-color").forEach { text ->
                    val contrast = contrastOf(text, outline)
                    assertTrue("$theme, $layer: $text on $outline is $contrast", contrast >= MIN_CONTRAST)
                }
            }
        }

    private fun symbolPaintsOf(theme: MapTheme): Map<String, JsonObject> =
        Json
            .parseToJsonElement(assets.readMapStyle(theme))
            .jsonObject
            .getValue("layers")
            .jsonArray
            .map { it.jsonObject }
            .filter { it.getValue("type").jsonPrimitive.content == "symbol" && "paint" in it }
            .associate { it.getValue("id").jsonPrimitive.content to it.getValue("paint").jsonObject }

    // The colour may be one, or a "case" with one for each kind of place. Its last value is for the kinds the map does
    // not draw, and is the colour of the ground.
    private fun coloursIn(
        paint: JsonObject,
        property: String,
    ): List<Color> {
        val value = paint.getValue(property)
        val drawn = (value as? JsonArray)?.dropLast(1)?.toString() ?: value.toString()
        val colours = HEX_COLOUR.findAll(drawn).map { Color(it.value.toColorInt()) }.toList()
        assertTrue("No colour in $property", colours.isNotEmpty())
        return colours
    }

    private fun contrastOf(
        first: Color,
        second: Color,
    ): Double {
        val a = first.luminance()
        val b = second.luminance()
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private companion object {
        const val MIN_CONTRAST = 4.5
        val HEX_COLOUR = Regex("#[0-9a-fA-F]{6}")
    }
}
