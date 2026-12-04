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
            val viewModel = WikipediaViewModel(shelfOf(TestWikipedia()), testDispatcher)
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
            val viewModel = WikipediaViewModel(shelfOf(TestWikipedia()), testDispatcher).also { advanceUntilIdle() }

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
            val viewModel = WikipediaViewModel(shelfOf(TestWikipedia()), testDispatcher).also { advanceUntilIdle() }

            viewModel.open("Hipotermia")
            assertEquals("Hipotermia", viewModel.state.value.openArticle)

            viewModel.closeArticle()
            assertNull(viewModel.state.value.openArticle)
        }

    @Test
    fun showsAPageOfTheIndexAndGoesBackToTheStart() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel(shelfOf(TestWikipedia()), testDispatcher).also { advanceUntilIdle() }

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
                val viewModel = WikipediaViewModel(shelfOf(TestWikipedia(list = list)), testDispatcher)
                advanceUntilIdle()

                assertEquals(ArticleIndex.EMPTY, (viewModel.state.value.archive as ArchiveState.Ready).index)
                viewModel.search("hipot")
                advanceUntilIdle()
                assertEquals(listOf(ArticleTitle("Hipotermia", "Hipotermia")), viewModel.state.value.results)
            }
        }

    @Test
    fun readsAnotherWikipediaOfTheShelfAndClosesTheOneItWasReading() =
        runTest(testDispatcher) {
            val essential = TestWikipedia()
            val medicine = TestWikipedia(kind = WikipediaKind.Package(MEDICINE, WikipediaPackageVolumes.PHONE))
            val viewModel = WikipediaViewModel(shelfOf(essential, medicine), testDispatcher).also { advanceUntilIdle() }
            assertEquals(listOf(WikipediaKind.Essential, medicine.kind), viewModel.state.value.shelf)
            viewModel.search("hipot")
            viewModel.showIndexPage(IndexPage.AllArticles)
            advanceUntilIdle()

            viewModel.read(1)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(1, state.reading)
            assertEquals(medicine.kind, (state.archive as ArchiveState.Ready).kind)
            assertEquals("", state.query)
            assertNull(state.indexPage)
            assertEquals(1, essential.closings)
            assertEquals(0, medicine.closings)
        }

    @Test
    fun readingTheSameWikipediaAgainChangesNothing() =
        runTest(testDispatcher) {
            val essential = TestWikipedia()
            val viewModel = WikipediaViewModel(shelfOf(essential), testDispatcher).also { advanceUntilIdle() }
            viewModel.search("hipot")
            advanceUntilIdle()

            viewModel.read(0)
            viewModel.read(5)
            advanceUntilIdle()

            assertEquals("hipot", viewModel.state.value.query)
            assertEquals(0, essential.closings)
        }

    @Test
    fun aPackageDownloadedMeanwhileJoinsTheShelfWithoutChangingWhatIsRead() =
        runTest(testDispatcher) {
            val essential = TestWikipedia()
            val medicine = TestWikipedia(kind = WikipediaKind.Package(MEDICINE, WikipediaPackageVolumes.PHONE))
            val sources = mutableListOf<WikipediaSource>(essential)
            val viewModel = WikipediaViewModel({ sources.toList() }, testDispatcher).also { advanceUntilIdle() }

            sources += medicine
            viewModel.refreshShelf()
            advanceUntilIdle()

            assertEquals(listOf(WikipediaKind.Essential, medicine.kind), viewModel.state.value.shelf)
            assertEquals(0, viewModel.state.value.reading)
            assertEquals(0, essential.closings)
        }

    @Test
    fun aPackageDeletedWhileItWasReadGivesWayToTheEssentialOne() =
        runTest(testDispatcher) {
            val essential = TestWikipedia()
            val medicine = TestWikipedia(kind = WikipediaKind.Package(MEDICINE, WikipediaPackageVolumes.PHONE))
            val sources = mutableListOf<WikipediaSource>(essential, medicine)
            val viewModel = WikipediaViewModel({ sources.toList() }, testDispatcher).also { advanceUntilIdle() }
            viewModel.read(1)
            advanceUntilIdle()

            sources -= medicine
            viewModel.refreshShelf()
            advanceUntilIdle()

            assertEquals(listOf(WikipediaKind.Essential), viewModel.state.value.shelf)
            assertEquals(WikipediaKind.Essential, (viewModel.state.value.archive as ArchiveState.Ready).kind)
            assertEquals(1, medicine.closings)
        }

    @Test
    fun aNewerEssentialOneIsReadAsSoonAsItArrives() =
        runTest(testDispatcher) {
            val carried = TestWikipedia()
            val downloaded = TestWikipedia()
            val sources = mutableListOf<WikipediaSource>(carried)
            val viewModel = WikipediaViewModel({ sources.toList() }, testDispatcher).also { advanceUntilIdle() }
            viewModel.open("Hipotermia")

            sources[0] = downloaded
            viewModel.refreshShelf()
            advanceUntilIdle()

            assertEquals(1, carried.closings)
            assertNull(viewModel.state.value.openArticle)
            assertEquals(WikipediaKind.Essential, (viewModel.state.value.archive as ArchiveState.Ready).kind)
        }

    @Test
    fun anEmptyShelfHasNothingToRead() =
        runTest(testDispatcher) {
            val viewModel = WikipediaViewModel(shelfOf(), testDispatcher).also { advanceUntilIdle() }

            assertEquals(ArchiveState.Unavailable, viewModel.state.value.archive)
        }

    @Test
    fun saysWhenThereIsNoWikipediaOrItIsDamaged() =
        runTest(testDispatcher) {
            val failures = listOf(IOException("no file"), ZimFormatException("damaged"))

            failures.forEach { failure ->
                val viewModel = WikipediaViewModel(shelfOf(TestWikipedia(failure = failure)), testDispatcher)
                advanceUntilIdle()

                assertEquals(ArchiveState.Unavailable, viewModel.state.value.archive)
                assertNull(viewModel.content)
                viewModel.search("hipo")
                advanceUntilIdle()
                assertEquals(emptyList<ArticleTitle>(), viewModel.state.value.results)
            }
        }
}
