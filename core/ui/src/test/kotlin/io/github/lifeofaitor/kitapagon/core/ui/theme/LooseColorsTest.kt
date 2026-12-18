package io.github.lifeofaitor.kitapagon.core.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every colour comes from the palettes of the theme (decision 0030): a loose one would belong to only one mode. */
class LooseColorsTest {
    private val repository =
        File(
            System.getProperty("kitapagon.repository") ?: error("The Gradle build sets it; run the tests with Gradle."),
        )

    @Test
    fun noScreenWritesItsOwnColour() {
        val sources =
            listOf("app", "core", "feature")
                .flatMap { File(repository, it).walk().onEnter { directory -> directory.name != "build" } }
                .filter { it.extension == "kt" && "/src/main/" in it.path && "/core/ui/theme/" !in it.path }

        assertTrue(sources.size > 50)
        assertEquals(
            emptyList<String>(),
            sources.filter { LOOSE_COLOUR.containsMatchIn(it.readText()) }.map { it.path },
        )
    }

    private companion object {
        val LOOSE_COLOUR = Regex("""\bColor\(0x|\bColor\.(?!Unspecified|Transparent)[A-Z]""")
    }
}
