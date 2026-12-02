package io.github.lifeofaitor.kitapagon.core.zim

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class TitleSearchTest {
    private val archive = TestArchives.open()

    @AfterTest
    fun close() = archive.close()

    private fun titles(
        text: String,
        maxResults: Int = 10,
    ): List<String> = archive.searchTitles(text, maxResults).map { it.title }

    @Test
    fun findsEveryArticleWhoseTitleStartsWithTheTextInTheOrderOfTheTitles() {
        assertEquals(listOf("Hipo", "Hipotermia"), titles("Hipo"))
        assertEquals(listOf("Agua potable"), titles("Agua p"))
    }

    @Test
    fun aRedirectFindsItsArticleAndEachArticleAppearsOnce() {
        assertEquals(listOf("Hipotermia"), titles("Hipoté"))
        assertEquals(listOf("Hipotermia"), titles("Hipot"))
    }

    @Test
    fun aTextTypedInLowerCaseAlsoFindsTitlesThatStartWithACapital() {
        assertEquals(listOf("Hipotermia"), titles("hipot"))
        assertEquals(listOf("Ácido"), titles("ácido"))
    }

    @Test
    fun returnsNoMoreThanAskedForAndNothingForAnEmptyText() {
        assertEquals(listOf("Hipo"), titles("Hipo", maxResults = 1))
        assertEquals(emptyList(), titles("   "))
        assertEquals(emptyList(), titles("Zzz"))
        assertEquals(emptyList(), titles("Hipo", maxResults = -1))
        assertEquals(listOf("Hipo", "Hipotermia"), titles("Hipo", maxResults = Int.MAX_VALUE))
    }

    @Test
    fun onlyFrontArticlesAreFoundNotResourcesNorMetadata() {
        assertEquals(emptyList(), titles("estilo"))
        assertEquals(emptyList(), titles("Title"))
    }
}
