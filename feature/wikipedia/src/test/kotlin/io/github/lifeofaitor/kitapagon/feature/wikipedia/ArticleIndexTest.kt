package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ArticleIndexTest {
    private val archive = TestWikipedia().open()
    private val index = ArticleIndex.of(archive, EssentialWikipediaList.topicsOf(TEST_LIST))

    @After
    fun close() = archive.close()

    @Test
    fun givesEachTopicTheArticlesTheFileHasInTheOrderOfTheList() {
        assertEquals(
            listOf(
                IndexTopic(
                    "Frío y calor",
                    listOf(ArticleTitle("Hipotermia", "Hipotermia"), ArticleTitle("Quemadura", "Quemadura")),
                ),
                IndexTopic(
                    "Agua",
                    listOf(
                        ArticleTitle("Agua potable", "Agua_potable"),
                        ArticleTitle("Deshidratación", "Deshidratación"),
                    ),
                ),
                IndexTopic("Química", listOf(ArticleTitle("Ácido", "Ácido"))),
            ),
            index.topics,
        )
    }

    @Test
    fun listsEveryArticleInTheOrderOfASpanishDictionary() {
        assertEquals(
            listOf("Ácido", "Agua potable", "Deshidratación", "Hipotermia", "Quemadura"),
            index.allArticles.map { it.title },
        )
    }

    @Test
    fun withoutTopicsThereIsNoIndex() {
        assertEquals(ArticleIndex.EMPTY, ArticleIndex.of(archive, emptyList()))
    }
}
