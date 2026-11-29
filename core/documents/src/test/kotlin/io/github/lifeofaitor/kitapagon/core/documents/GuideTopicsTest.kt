package io.github.lifeofaitor.kitapagon.core.documents

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GuideTopicsTest {
    @Test
    fun readsTheTitleTheSectionsAndTheSourcesOfEachLine() {
        val topic =
            GuideTopics.topicOf(
                """
                # La nevera

                - Evita abrirla. [fuente-a] [fuente-b]

                ## Medicamentos

                - No les pongas hielo directamente. [fuente-b]
                - Repónlos cuanto antes. [fuente-c]
                """.trimIndent(),
            )

        val medicines =
            listOf(
                GuideLine("No les pongas hielo directamente.", listOf("fuente-b")),
                GuideLine("Repónlos cuanto antes.", listOf("fuente-c")),
            )
        val first = GuideSection(heading = null, listOf(GuideLine("Evita abrirla.", listOf("fuente-a", "fuente-b"))))
        assertEquals(GuideTopic("La nevera", listOf(first, GuideSection("Medicamentos", medicines))), topic)
    }

    @Test
    fun listsEachSourceOnceInTheOrderItFirstAppears() {
        val topic = GuideTopics.topicOf("# Tema\n\n- Uno. [b] [a]\n- Dos. [a] [c]\n")

        assertEquals(listOf("b", "a", "c"), topic.sourceIds)
    }

    @Test
    fun aLineWithoutASourceIsRejected() {
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n\n- Sin fuente.\n") }
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n\n- [solo-la-fuente]\n") }
    }

    @Test
    fun aSourceInTheMiddleOfTheLineIsRejected() {
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n\n- Una [a] frase. [b]\n") }
    }

    @Test
    fun aParagraphIsRejectedBecauseItWouldHaveNoSource() {
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n\nUn párrafo. [a]\n") }
    }

    @Test
    fun aTopicNeedsATitleFirstAndLinesUnderEveryHeading() {
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("- Una línea. [a]\n") }
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n") }
        val emptyHeading = "# Tema\n\n## Vacío\n\n## Otro\n\n- Uno. [a]\n"
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf(emptyHeading) }
        assertFailsWith<IllegalArgumentException> { GuideTopics.topicOf("# Tema\n\n# Otro título\n\n- Uno. [a]\n") }
    }
}
