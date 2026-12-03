package io.github.lifeofaitor.kitapagon.core.documents

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EssentialWikipediaListTest {
    private val list =
        """
        # Wikipedia esencial

        ## Criterio

        - Not a title: part of the criteria.

        ## Artículos (3)

        ### Primeros auxilios y urgencias (2)

        - Primeros auxilios
        - Agua potable

        ### Frío, calor y agua en el cuerpo (1)

        - Hipotermia

        ## Notas

        - Not a title either.
        """.trimIndent()

    @Test
    fun readsTheTopicsOfTheArticlesSectionWithTheirTitlesInOrder() {
        assertEquals(
            listOf(
                EssentialTopic("Primeros auxilios y urgencias", listOf("Primeros auxilios", "Agua potable")),
                EssentialTopic("Frío, calor y agua en el cuerpo", listOf("Hipotermia")),
            ),
            EssentialWikipediaList.topicsOf(list),
        )
        assertEquals(listOf("Primeros auxilios", "Agua potable", "Hipotermia"), EssentialWikipediaList.titlesOf(list))
    }

    @Test
    fun refusesABrokenList() {
        val broken =
            listOf(
                "# Sin artículos\n\n### Frío\n\n- Hipotermia",
                "## Artículos\n\nNada.",
                "## Artículos\n\n- Hipotermia",
                "## Artículos\n\n### Frío\n\n- Hipotermia\n- ",
                "## Artículos\n\n### Frío\n\n- Hipotermia\n\n### Agua\n\n- Hipotermia",
                "## Artículos\n\n### Frío\n\n### Agua\n\n- Agua potable",
                "## Artículos (3)\n\n### Frío\n\n- Hipotermia",
                "## Artículos\n\n### Frío (2)\n\n- Hipotermia",
            )

        broken.forEach { text ->
            assertFailsWith<IllegalArgumentException>(
                text,
            ) { EssentialWikipediaList.topicsOf(text) }
        }
    }

    @Test
    fun theApprovedListHasAsManyArticlesAsItsHeadingsSay() {
        // Tests run from the folder of the module.
        val approved = File("../../docs/wikipedia-esencial.md").readText()

        val topics = EssentialWikipediaList.topicsOf(approved)

        assertTrue(topics.size > 1)
        assertTrue(topics.flatMap { it.titles }.none { it.contains('_') }, "Titles are written with spaces")
    }
}
