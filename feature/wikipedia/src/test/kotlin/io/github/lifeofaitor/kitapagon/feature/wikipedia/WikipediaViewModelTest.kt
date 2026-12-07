package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

// Replacing the main dispatcher is still marked experimental, but it is the documented way to test
// code that runs in viewModelScope.
@OptIn(ExperimentalCoroutinesApi::class)
class WikipediaViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun useTestDispatcherAsMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun opensTheArchiveWithItsDateAndItsMainPage() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel({ TestWikipedia() }, testDispatcher)
            assertEquals(ArchiveState.Opening, viewModel.state.value.archive)

            advanceUntilIdle()

            val ready = viewModel.state.value.archive as ArchiveState.Ready
            assertEquals("2026-12-02", ready.generatedOn)
            assertEquals(ArticleTitle("Portada", "Portada"), ready.mainPage)
            assertEquals(listOf("Frío y calor", "Agua", "Química"), ready.index.topics.map { it.name })
            assertNotNull(viewModel.content)
        }

    @Test
    fun searchesTheTitlesAsTheyAreTyped() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel({ TestWikipedia() }, testDispatcher).also { advanceUntilIdle() }

            viewModel.search("hipo")
            advanceUntilIdle()
            assertEquals(
                listOf(ArticleTitle("Hipo", "Hipo"), ArticleTitle("Hipotermia", "Hipotermia")),
                viewModel.state.value.results,
            )

            viewModel.search("Agua p")
            advanceUntilIdle()
            assertEquals(listOf(ArticleTitle("Agua potable", "Agua_potable")), viewModel.state.value.results)

            viewModel.search(" ")
            advanceUntilIdle()
            assertEquals(emptyList<ArticleTitle>(), viewModel.state.value.results)
            assertEquals(" ", viewModel.state.value.query)
        }

    @Test
    fun opensAnArticleAndGoesBackToTheSearch() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel({ TestWikipedia() }, testDispatcher).also { advanceUntilIdle() }

            viewModel.open("Hipotermia")
            assertEquals("Hipotermia", viewModel.state.value.openArticle)

            viewModel.closeArticle()
            assertNull(viewModel.state.value.openArticle)
        }

    @Test
    fun showsAPageOfTheIndexAndGoesBackToTheStart() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel({ TestWikipedia() }, testDispatcher).also { advanceUntilIdle() }

            viewModel.showIndexPage(IndexPage.Topic(1))
            assertEquals(IndexPage.Topic(1), viewModel.state.value.indexPage)
            viewModel.open("Agua_potable")
            viewModel.closeArticle()
            assertEquals(IndexPage.Topic(1), viewModel.state.value.indexPage)

            viewModel.closeIndexPage()
            assertNull(viewModel.state.value.indexPage)
        }

    @Test
    fun withoutItsListTheWikipediaIsStillSearchedByTitle() =
        runTest(testDispatcher) {
            val lists = listOf<() -> String>({ throw IOException("no list") }, { "## Artículos\n\n- Sin tema" })

            lists.forEach { list ->
                val viewModel = WikipediaViewModel({ TestWikipedia(list = list) }, testDispatcher)
                advanceUntilIdle()

                assertEquals(ArticleIndex.EMPTY, (viewModel.state.value.archive as ArchiveState.Ready).index)
                viewModel.search("hipot")
                advanceUntilIdle()
                assertEquals(listOf(ArticleTitle("Hipotermia", "Hipotermia")), viewModel.state.value.results)
            }
        }

    @Test
    fun aSearchThatCannotReadTheFileFindsNothingInsteadOfClosingTheApp() =
        runTest(testDispatcher) {
            val wikipedia = TestWikipedia()
            val viewModel = WikipediaViewModel({ wikipedia }, testDispatcher).also { advanceUntilIdle() }

            wikipedia.loseTheFile()
            viewModel.search("hipo")
            advanceUntilIdle()

            assertEquals(emptyList<ArticleTitle>(), viewModel.state.value.results)
        }

    @Test
    fun saysTheWikipediaIsUnavailableWhenItsStartCannotBeRead() =
        runTest(testDispatcher) {
            val wikipedia = TestWikipedia(losesTheFileOnceOpen = true)
            val viewModel = WikipediaViewModel({ wikipedia }, testDispatcher)
            advanceUntilIdle()

            assertEquals(ArchiveState.Unavailable, viewModel.state.value.archive)
            assertEquals(1, wikipedia.closings)
        }

    @Test
    fun saysWhenThereIsNoWikipediaOrItIsDamaged() =
        runTest(testDispatcher) {
            val failures = listOf(IOException("no file"), ZimFormatException("damaged"))

            failures.forEach { failure ->
                val viewModel = WikipediaViewModel({ TestWikipedia(failure = failure) }, testDispatcher)
                advanceUntilIdle()

                assertEquals(ArchiveState.Unavailable, viewModel.state.value.archive)
                assertNull(viewModel.content)
                viewModel.search("hipo")
                advanceUntilIdle()
                assertEquals(emptyList<ArticleTitle>(), viewModel.state.value.results)
            }
        }
}
