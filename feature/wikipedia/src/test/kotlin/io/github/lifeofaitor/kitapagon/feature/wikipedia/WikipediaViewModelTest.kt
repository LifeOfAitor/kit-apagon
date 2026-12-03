package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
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
    private val testArchive = WikipediaOpener { ZimArchive.open(FileZimSource(TestArchives.file), ZstdJniDecompressor) }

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
            val viewModel = WikipediaViewModel(testArchive, testDispatcher)
            assertEquals(ArchiveState.Opening, viewModel.state.value.archive)

            advanceUntilIdle()

            assertEquals(
                ArchiveState.Ready(generatedOn = "2026-12-02", mainPage = ArticleTitle("Portada", "Portada")),
                viewModel.state.value.archive,
            )
            assertNotNull(viewModel.content)
        }

    @Test
    fun searchesTheTitlesAsTheyAreTyped() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel(testArchive, testDispatcher).also { advanceUntilIdle() }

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
            val viewModel = WikipediaViewModel(testArchive, testDispatcher).also { advanceUntilIdle() }

            viewModel.open("Hipotermia")
            assertEquals("Hipotermia", viewModel.state.value.openArticle)

            viewModel.closeArticle()
            assertNull(viewModel.state.value.openArticle)
        }

    @Test
    fun saysWhenThereIsNoWikipediaOrItIsDamaged() =
        runTest(testDispatcher) {
            val failures = listOf(IOException("no file"), ZimFormatException("damaged"))

            failures.forEach { failure ->
                val viewModel = WikipediaViewModel({ throw failure }, testDispatcher)
                advanceUntilIdle()

                assertEquals(ArchiveState.Unavailable, viewModel.state.value.archive)
                assertNull(viewModel.content)
                viewModel.search("hipo")
                advanceUntilIdle()
                assertEquals(emptyList<ArticleTitle>(), viewModel.state.value.results)
            }
        }
}
