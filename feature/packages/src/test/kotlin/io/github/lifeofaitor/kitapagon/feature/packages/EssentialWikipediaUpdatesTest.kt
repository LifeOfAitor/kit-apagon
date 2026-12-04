package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// Advancing the test scheduler is still marked experimental, but it is the documented way to run
// what the updates start in their scope.
@OptIn(ExperimentalCoroutinesApi::class)
class EssentialWikipediaUpdatesTest {
    private val january = essentialWikipedia(generatedOn = "2027-01-02")
    private val downloads = FakeEssentialWikipediaDownloads()

    @Test
    fun offersTheEssentialWikipediaOfTheListWhenItIsNewerThanTheOneOnThePhone() =
        runTest {
            val updates = essentialUpdates(onThePhone = "2026-12-03")

            updates.offerFrom(listWith(january))
            advanceUntilIdle()

            assertEquals(EssentialWikipediaStatus.Newer(january), updates.state.value)
            assertEquals(emptyList<Any>(), downloads.started)
        }

    @Test
    fun saysItIsUpToDateWhenThePhoneAlreadyHasItOrTheListHasNone() =
        runTest {
            val updates = essentialUpdates(onThePhone = "2027-01-02")
            assertEquals(EssentialWikipediaStatus.NotCompared, updates.state.value)

            updates.offerFrom(listWith(january))
            advanceUntilIdle()
            assertEquals(EssentialWikipediaStatus.UpToDate("2027-01-02"), updates.state.value)

            updates.offerFrom(municipalityList())
            advanceUntilIdle()
            assertEquals(EssentialWikipediaStatus.UpToDate("2027-01-02"), updates.state.value)
        }

    @Test
    fun aPhoneThatCannotSayTheDateOfItsOwnIsOfferedTheOneOfTheList() =
        runTest {
            val updates = essentialUpdates(onThePhone = null)

            updates.offerFrom(listWith(january))
            advanceUntilIdle()

            assertEquals(EssentialWikipediaStatus.Newer(january), updates.state.value)
        }

    @Test
    fun downloadsItOnlyWhenThePersonAsksAndFollowsTheDownload() =
        runTest {
            val list = listWith(january)
            val updates = essentialUpdates(onThePhone = "2026-12-03").also { it.offerFrom(list) }
            advanceUntilIdle()

            updates.update()
            advanceUntilIdle()
            assertEquals(listOf(DownloadableEssential.of(list)), downloads.started)
            assertEquals(EssentialWikipediaStatus.Newer(january, DownloadState.Waiting), updates.state.value)

            downloads.moveLastJobTo(DownloadState.Running(DownloadProgress(1_000, 4_000)))
            advanceUntilIdle()
            val running = DownloadState.Running(DownloadProgress(1_000, 4_000))
            assertEquals(EssentialWikipediaStatus.Newer(january, running), updates.state.value)

            downloads.moveLastJobTo(DownloadState.Installed)
            advanceUntilIdle()
            assertEquals(EssentialWikipediaStatus.Newer(january, DownloadState.Installed), updates.state.value)
        }

    @Test
    fun lookingForUpdatesAgainKeepsTheDownloadThatIsGoingOn() =
        runTest {
            val updates = essentialUpdates(onThePhone = "2026-12-03").also { it.offerFrom(listWith(january)) }
            advanceUntilIdle()
            updates.update()
            advanceUntilIdle()

            updates.offerFrom(listWith(january))
            advanceUntilIdle()

            assertEquals(EssentialWikipediaStatus.Newer(january, DownloadState.Waiting), updates.state.value)
        }

    @Test
    fun withoutAnOfferThereIsNothingToDownload() =
        runTest {
            val updates = essentialUpdates(onThePhone = "2026-12-03")

            updates.update()
            advanceUntilIdle()

            assertEquals(emptyList<Any>(), downloads.started)
            assertEquals(EssentialWikipediaStatus.NotCompared, updates.state.value)
        }

    private fun listWith(essential: EssentialWikipedia) =
        municipalityList(wikipedia = WikipediaIndex(essential, emptyList())).copy(dataVersion = "2027-01-02")

    // A scope that ends with the test, whose work advanceUntilIdle runs (it skips background work).
    private fun TestScope.essentialUpdates(onThePhone: String?): EssentialWikipediaUpdates {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return EssentialWikipediaUpdates(
            essentialWikipediaSources(onThePhone, downloads),
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + dispatcher),
            dispatcher,
        )
    }
}
