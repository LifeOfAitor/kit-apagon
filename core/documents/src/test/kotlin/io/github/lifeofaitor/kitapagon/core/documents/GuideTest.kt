package io.github.lifeofaitor.kitapagon.core.documents

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GuideTest {
    private val sourcesJson =
        """
        {"reviewed": "2026-11-29", "sources": [
          {"id": "a", "organization": "A", "title": "Título A", "address": "https://example.org/a",
           "date": "2025-04-29", "dateMeaning": "published"},
          {"id": "b", "organization": "B", "title": "Título B", "address": "https://example.org/b",
           "date": "2026-11-29", "dateMeaning": "consulted"}
        ]}
        """.trimIndent()

    @Test
    fun keepsTheTopicsInOrderAndGivesTheSourcesOfEach() {
        val guide = Guide.of(listOf("# Primero\n\n- Uno. [b] [a]\n", "# Segundo\n\n- Dos. [a]\n"), sourcesJson)

        assertEquals(listOf("Primero", "Segundo"), guide.topics.map { it.title })
        assertEquals(listOf("B", "A"), guide.sourcesOf(guide.topics.first()).map { it.organization })
    }

    @Test
    fun aTopicThatCitesAnUnlistedSourceIsRejected() {
        assertFailsWith<IllegalArgumentException> { Guide.of(listOf("# Tema\n\n- Uno. [c]\n"), sourcesJson) }
    }

    @Test
    fun aGuideWithoutTopicsIsRejected() {
        assertFailsWith<IllegalArgumentException> { Guide.of(emptyList(), sourcesJson) }
    }
}
