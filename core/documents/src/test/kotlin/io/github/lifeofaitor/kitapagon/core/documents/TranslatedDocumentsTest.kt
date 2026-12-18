package io.github.lifeofaitor.kitapagon.core.documents

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Compares each document in Basque with the one in Spanish, which is the one reviewed against the sources (decision
 * 0029). It cannot tell whether a line is well translated: that is the review by people. It does tell when a line, a
 * source or a figure, such as "72 horas" or "112", is missing or different.
 */
class TranslatedDocumentsTest {
    private val docs =
        File(System.getProperty("kitapagon.docs") ?: error("The Gradle build sets it; run it with Gradle."))

    @Test
    fun everyTopicOfTheGuideIsInBasqueWithTheSameLinesAndSources() {
        val topics = topicFilesIn(File(docs, "guia"))
        val translated = topicFilesIn(File(docs, "guia/eu"))

        assertTrue(topics.isNotEmpty())
        assertEquals(topics.map { it.name }, translated.map { it.name })
        topics.zip(translated) { spanish, basque ->
            assertSameTopic(
                spanish.name,
                GuideTopics.topicOf(spanish.readText()),
                GuideTopics.topicOf(basque.readText()),
            )
        }
    }

    @Test
    fun theBatteryTipsAreInBasqueWithTheSameLines() =
        assertSameTopic(
            "bateria.md",
            GuideTopics.tipsOf(File(docs, "consejos/bateria.md").readText()),
            GuideTopics.tipsOf(File(docs, "consejos/eu/bateria.md").readText()),
        )

    @Test
    fun thePrivacyPolicySaysTheSameInBasque() {
        val spanish = PlainDocument.blocksOf(File(docs, "privacidad.md").readText())
        val basque = PlainDocument.blocksOf(File(docs, "privacidad.eu.md").readText())

        assertEquals(spanish.map { it::class }, basque.map { it::class })
        spanish.zip(basque) { original, translation ->
            assertEquals(figuresOf(original.text), figuresOf(translation.text), original.text)
            assertEquals(addressesOf(original.text), addressesOf(translation.text), original.text)
        }
    }

    private fun assertSameTopic(
        name: String,
        spanish: GuideTopic,
        basque: GuideTopic,
    ) {
        assertEquals(spanish.sections.map { it.heading != null }, basque.sections.map { it.heading != null }, name)
        assertEquals(spanish.sections.map { it.lines.size }, basque.sections.map { it.lines.size }, name)
        val pairs = spanish.sections.flatMap { it.lines }.zip(basque.sections.flatMap { it.lines })
        pairs.forEach { (original, translation) ->
            assertEquals(original.sourceIds, translation.sourceIds, original.text)
            assertEquals(figuresOf(original.text), figuresOf(translation.text), original.text)
        }
    }

    private fun topicFilesIn(directory: File) =
        directory.listFiles { file -> TOPIC_FILE.matches(file.name) }.orEmpty().sortedBy { it.name }

    private fun figuresOf(text: String) =
        FIGURE
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private fun addressesOf(text: String) =
        ADDRESS
            .findAll(text)
            .map { it.value }
            .sorted()
            .toList()

    private companion object {
        val TOPIC_FILE = Regex("""\d{2}-[a-z0-9-]+\.md""")
        val FIGURE = Regex("""\d+(?:[.,]\d+)*""")
        val ADDRESS = Regex("""https?://\S+|\S+@\S+""")
    }
}
