package io.github.lifeofaitor.kitapagon.core.documents

/** One topic of the offline guide, such as what to do with the fridge (decision 0019). */
data class GuideTopic(
    val title: String,
    val sections: List<GuideSection>,
) {
    /** The sources this topic cites, each once, in the order they first appear. */
    val sourceIds: List<String>
        get() = sections.flatMap { section -> section.lines.flatMap { it.sourceIds } }.distinct()
}

/** The lines under one heading; only the first section of a topic may come without a heading. */
data class GuideSection(
    val heading: String?,
    val lines: List<GuideLine>,
)

/** One recommendation and the identifiers of the sources it comes from. */
data class GuideLine(
    val text: String,
    val sourceIds: List<String>,
)

/**
 * Reads a topic of the guide, written with the marks of [PlainDocument]: one "# " title, "## " headings
 * and "- " lines. Each line ends with the identifiers of its sources between brackets, such as
 * "[aesan-nevera]", so no recommendation can reach the app without a source (decision 0019). The topics
 * are part of the app, so a topic that breaks these rules throws IllegalArgumentException.
 */
object GuideTopics {
    private val LINE_WITH_SOURCES = Regex("""^(.*?\S)((?:\s+\[[a-z0-9-]+])+)$""")
    private val SOURCE_ID = Regex("""\[([a-z0-9-]+)]""")

    fun topicOf(text: String): GuideTopic = topicOf(text, ::lineWithSourcesOf)

    /**
     * Reads common-sense tips written like a topic but without sources, such as how to make the battery last
     * (decision 0026). A line that cites a source belongs in the guide, so it throws IllegalArgumentException.
     */
    fun tipsOf(text: String): GuideTopic =
        topicOf(text) { written ->
            require(
                !SOURCE_ID.containsMatchIn(written),
            ) { "Tips have no sources; this line belongs in the guide: $written" }
            GuideLine(written, sourceIds = emptyList())
        }

    private fun topicOf(
        text: String,
        lineOf: (String) -> GuideLine,
    ): GuideTopic {
        val blocks = PlainDocument.blocksOf(text)
        val title = requireNotNull(blocks.firstOrNull() as? DocumentBlock.Title) { "A topic starts with its title." }
        val sections = mutableListOf<GuideSection>()
        blocks.drop(1).forEach { block ->
            when (block) {
                is DocumentBlock.Heading -> sections += GuideSection(block.text, lines = emptyList())
                is DocumentBlock.Bullet -> sections.addLine(lineOf(block.text))
                else -> throw IllegalArgumentException("Only headings and lines may follow the title: ${block.text}")
            }
        }
        require(sections.isNotEmpty() && sections.all { it.lines.isNotEmpty() }) {
            "Every part of the topic \"${title.text}\" needs at least one line."
        }
        return GuideTopic(title.text, sections)
    }

    private fun MutableList<GuideSection>.addLine(line: GuideLine) {
        if (isEmpty()) {
            add(GuideSection(heading = null, lines = listOf(line)))
        } else {
            set(lastIndex, last().let { section -> section.copy(lines = section.lines + line) })
        }
    }

    private fun lineWithSourcesOf(written: String): GuideLine {
        val match = requireNotNull(LINE_WITH_SOURCES.matchEntire(written)) { "This line has no source: $written" }
        val (text, sources) = match.destructured
        require('[' !in text) { "The sources go at the end of the line: $written" }
        return GuideLine(text, SOURCE_ID.findAll(sources).map { it.groupValues[1] }.toList())
    }
}
