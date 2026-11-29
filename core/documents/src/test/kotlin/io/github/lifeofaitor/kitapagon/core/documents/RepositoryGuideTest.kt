package io.github.lifeofaitor.kitapagon.core.documents

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Checks the guide that people review, in docs/guia, against the register of sources, docs/FUENTES.md
 * (decision 0019). It cannot tell whether a line says what its source says: that is the review by people.
 */
class RepositoryGuideTest {
    private val guideDirectory = File(requiredProperty("kitapagon.guide"))
    private val register = File(requiredProperty("kitapagon.sourcesRegister")).readText()

    @Test
    fun everyTopicReadsAndEveryLineCitesAListedSource() {
        val guide = repositoryGuide()

        assertTrue(guide.topics.all { topic -> topic.sections.all { section -> section.lines.isNotEmpty() } })
    }

    @Test
    fun everySourceIsReviewedInTheRegisterWithTheSameAddress() {
        val reviewedRows = registerRows().filter { it.state == REVIEWED }.associateBy { it.id }

        repositoryGuide().sources.sources.forEach { source ->
            val row = reviewedRows[source.id] ?: fail("${source.id} is not \"Revisada\" in docs/FUENTES.md")
            assertTrue(source.address in row.address, "${source.id} has another address in docs/FUENTES.md")
        }
    }

    @Test
    fun everySourceOfTheAppIsCitedAndEveryReviewedSourceIsInTheApp() {
        val guide = repositoryGuide()
        val cited = guide.topics.flatMap { it.sourceIds }.toSet()
        val listed =
            guide.sources.sources
                .map { it.id }
                .toSet()
        val reviewed = registerRows().filter { it.state == REVIEWED }.map { it.id }.toSet()

        assertEquals(listed, cited, "fuentes.json lists a source that no line cites")
        assertEquals(reviewed, listed, "docs/FUENTES.md and fuentes.json list different reviewed sources")
    }

    private fun repositoryGuide(): Guide {
        val topicFiles =
            guideDirectory.listFiles { file -> TOPIC_FILE.matches(file.name) }.orEmpty().sortedBy { it.name }
        return Guide.of(topicFiles.map { it.readText() }, File(guideDirectory, "fuentes.json").readText())
    }

    private data class RegisterRow(
        val id: String,
        val address: String,
        val state: String,
    )

    // A row of the table of sources: | `id` | source | organization | address | date | conditions | state | review |
    private fun registerRows(): List<RegisterRow> =
        register
            .lineSequence()
            .mapNotNull { line -> ROW.matchEntire(line) }
            .map { match ->
                val cells = match.value.split("|").map { it.trim() }
                RegisterRow(id = match.groupValues[1], address = cells[ADDRESS_CELL], state = cells[STATE_CELL])
            }.toList()

    private companion object {
        const val REVIEWED = "Revisada"
        const val ADDRESS_CELL = 4
        const val STATE_CELL = 7
        val TOPIC_FILE = Regex("""\d{2}-[a-z0-9-]+\.md""")
        val ROW = Regex("""^\| `([a-z0-9-]+)` \|.*\|$""")

        fun requiredProperty(name: String): String =
            System.getProperty(name) ?: error("The Gradle build sets $name; run the tests with Gradle.")
    }
}
