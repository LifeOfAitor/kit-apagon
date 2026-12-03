package io.github.lifeofaitor.kitapagon.core.documents

/** A topic of the approved list of the essential Wikipedia, with the titles of its articles in order. */
data class EssentialTopic(
    val name: String,
    val titles: List<String>,
)

/**
 * Reads the approved list of the essential Wikipedia (docs/wikipedia-esencial.md, decision 0022): under the
 * "## Artículos" section, one "### " heading per topic and one "- " line per article. The publication generates the
 * file from it and the app shows its topics as the index.
 */
object EssentialWikipediaList {
    private const val SECTION = "## Artículos"
    private const val NEXT_SECTION = "## "
    private const val TOPIC = "### "
    private const val ITEM = "- "
    private val DECLARED_COUNT = Regex("""\s*\((\d+)\)\s*$""")

    /**
     * The topics in order. Throws IllegalArgumentException for a broken list: no section, an article outside a
     * topic, an empty or repeated title, or a heading that declares another number of articles than it lists.
     */
    fun topicsOf(markdown: String): List<EssentialTopic> {
        val lines = markdown.lines()
        val start = lines.indexOfFirst { it.startsWith(SECTION) }
        require(start >= 0) { "The list has no \"$SECTION\" section." }
        val topics = topicsIn(lines.drop(start + 1).takeWhile { !it.startsWith(NEXT_SECTION) })
        val titles = topics.flatMap { it.titles }
        require(topics.isNotEmpty() && topics.all { it.titles.isNotEmpty() }) { "The list has a topic without titles." }
        require(titles.none(String::isEmpty)) { "The list has an empty title." }
        val repeated = titles.groupBy { it }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "These titles appear more than once: $repeated" }
        requireDeclaredCount(lines[start], titles.size)
        return topics
    }

    fun titlesOf(markdown: String): List<String> = topicsOf(markdown).flatMap { it.titles }

    private fun topicsIn(section: List<String>): List<EssentialTopic> {
        val headings = mutableListOf<String>()
        val titles = mutableListOf<MutableList<String>>()
        section.forEach { line ->
            when {
                line.startsWith(TOPIC) -> {
                    headings += line
                    titles += mutableListOf<String>()
                }

                line.startsWith(ITEM) -> {
                    require(titles.isNotEmpty()) { "An article comes before any topic: $line" }
                    titles.last() += line.removePrefix(ITEM).trim()
                }
            }
        }
        return headings.zip(titles) { heading, topicTitles ->
            requireDeclaredCount(heading, topicTitles.size)
            EssentialTopic(heading.removePrefix(TOPIC).replace(DECLARED_COUNT, "").trim(), topicTitles)
        }
    }

    // A heading may say how many articles it has, such as "### Agua (8)" or "## Artículos (199)".
    private fun requireDeclaredCount(
        heading: String,
        actual: Int,
    ) {
        val declared =
            DECLARED_COUNT
                .find(heading)
                ?.groupValues
                ?.get(1)
                ?.toInt() ?: return
        require(declared == actual) { "\"${heading.trim()}\" declares $declared articles but lists $actual." }
    }
}
