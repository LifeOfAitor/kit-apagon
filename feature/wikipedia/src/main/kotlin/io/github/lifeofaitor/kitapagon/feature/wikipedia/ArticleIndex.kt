package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.documents.EssentialTopic
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimEntry
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.text.Collator
import java.util.Locale

data class ArticleTitle(
    val title: String,
    val path: String,
)

internal fun articleTitleOf(entry: ZimEntry.Content) = ArticleTitle(entry.title.ifBlank { entry.path }, entry.path)

/** The articles whose title starts with [query]. A damaged title list gives none instead of closing the screen. */
internal fun ZimArchive.titlesStartingWith(
    query: String,
    maxResults: Int,
): List<ArticleTitle> =
    try {
        searchTitles(query, maxResults).map(::articleTitleOf)
    } catch (expectedForADamagedFile: ZimFormatException) {
        emptyList()
    }

data class IndexTopic(
    val name: String,
    val articles: List<ArticleTitle>,
)

/** What the Wikipedia has, by topic and from A to Z, so that it can be read without guessing a title. */
data class ArticleIndex(
    val topics: List<IndexTopic>,
    val allArticles: List<ArticleTitle>,
) {
    companion object {
        val EMPTY = ArticleIndex(emptyList(), emptyList())

        // In the order of a Spanish dictionary: "Ácido" next to "Agua", not after "Zinc".
        private val spanishOrder = Collator.getInstance(Locale.forLanguageTag("es-ES"))

        /**
         * The topics of the approved list with the articles the archive has. A list newer than the archive may name
         * articles it does not have yet: they are left out, and so is a topic with none.
         */
        fun of(
            archive: ZimArchive,
            topics: List<EssentialTopic>,
        ): ArticleIndex {
            val indexTopics =
                topics
                    .map { topic -> IndexTopic(topic.name, topic.titles.mapNotNull { articleOf(archive, it) }) }
                    .filter { it.articles.isNotEmpty() }
            val all =
                indexTopics
                    .flatMap { it.articles }
                    .distinctBy { it.path }
                    .sortedWith(compareBy(spanishOrder) { it.title })
            return ArticleIndex(indexTopics, all)
        }

        // mwoffliner keeps the title with underscores as the path of each article, as the publication checks.
        private fun articleOf(
            archive: ZimArchive,
            title: String,
        ): ArticleTitle? =
            try {
                archive.entry(title.replace(' ', '_'))?.let { ArticleTitle(title, it.path) }
            } catch (expectedForADamagedFile: ZimFormatException) {
                null
            }
    }
}
