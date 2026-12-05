package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress
import io.github.lifeofaitor.kitapagon.core.packagedownload.MunicipalityListFetch
import io.github.lifeofaitor.kitapagon.core.packagedownload.ProvinceDetailsFetch
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.provinceDetails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Advancing the test scheduler is still marked experimental, but it is the documented way to run
// what the updates start in their scope.
@OptIn(ExperimentalCoroutinesApi::class)
class MunicipalityUpdatesTest {
    private val irun = PackageId.parseOrNull("ES-20045")!!
    private val january: MunicipalityList = municipalityList().copy(dataVersion = "2027-01-02")
    private var listFetch: MunicipalityListFetch = MunicipalityListFetch.Valid(january)
    private var detailsFetch: ProvinceDetailsFetch =
        ProvinceDetailsFetch.Valid(provinceDetails().copy(dataVersion = "2027-01-02"))
    private val downloads = FakePackageDownloads()

    @Test
    fun onlyTheMunicipalitiesWithOlderDataOfferAnUpdate() =
        runTest {
            val updates = municipalityUpdates().also { it.checkForUpdates() }
            advanceUntilIdle()

            assertEquals(UpdateCheck.Checked(january), updates.state.value.check)
            assertTrue(updates.state.value.hasNewerDataFor(municipality(dataVersion = "2026-12-02")))
            assertTrue(updates.state.value.hasNewerDataFor(municipality(dataVersion = null)))
            assertFalse(updates.state.value.hasNewerDataFor(municipality(dataVersion = "2027-01-02")))
        }

    @Test
    fun beforeLookingForUpdatesNothingIsOffered() =
        runTest {
            val updates = municipalityUpdates()

            assertFalse(updates.state.value.hasNewerDataFor(municipality(dataVersion = "2026-12-02")))
            updates.update(irun)
            assertEquals(emptyList<Any>(), downloads.started)
        }

    @Test
    fun saysWhyItCouldNotLookForUpdates() =
        runTest {
            listFetch = MunicipalityListFetch.Failed(DownloadFailure.NETWORK)
            val updates = municipalityUpdates().also { it.checkForUpdates() }
            advanceUntilIdle()

            assertEquals(UpdateCheck.Failed(ListProblem.NO_CONNECTION), updates.state.value.check)
        }

    @Test
    fun updatesTheMunicipalityChosenWithTheNewDataAndForgetsItOnceInstalled() =
        runTest {
            val updates = checkedUpdates()

            updates.update(irun)
            assertEquals(MunicipalityUpdate.Preparing, updates.state.value.updates[irun])
            advanceUntilIdle()
            assertEquals(
                "2027-01-02",
                downloads.started
                    .single()
                    .info.dataVersion,
            )
            downloads.moveLastJobTo(DownloadState.Running(DownloadProgress(1, 2)))
            advanceUntilIdle()
            assertEquals(
                MunicipalityUpdate.Downloading(DownloadState.Running(DownloadProgress(1, 2))),
                updates.state.value.updates[irun],
            )
            downloads.moveLastJobTo(DownloadState.Installed)
            advanceUntilIdle()

            assertEquals(emptyMap<PackageId, MunicipalityUpdate>(), updates.state.value.updates)
        }

    @Test
    fun detailsThatCannotBeDownloadedLeaveTheUpdateToTryAgain() =
        runTest {
            detailsFetch = ProvinceDetailsFetch.Failed(DownloadFailure.NETWORK)
            val updates = checkedUpdates()

            updates.update(irun)
            advanceUntilIdle()

            assertEquals(MunicipalityUpdate.Unavailable, updates.state.value.updates[irun])
            assertEquals(emptyList<Any>(), downloads.started)
        }

    private fun TestScope.checkedUpdates(): MunicipalityUpdates =
        municipalityUpdates().also {
            it.checkForUpdates()
            advanceUntilIdle()
        }

    // A scope that ends with the test, whose work advanceUntilIdle runs (it skips background work).
    private fun TestScope.municipalityUpdates(): MunicipalityUpdates {
        val dispatcher = StandardTestDispatcher(testScheduler)
        return MunicipalityUpdates(
            UpdateSources(
                listLoader = { listFetch },
                detailsLoader = { _, _ -> detailsFetch },
                downloads = downloads,
                essentialWikipedia = essentialWikipediaSources(),
            ),
            CoroutineScope(SupervisorJob(backgroundScope.coroutineContext.job) + dispatcher),
            dispatcher,
        )
    }

    private fun municipality(dataVersion: String?) =
        InstalledMunicipality(irun, "Irun", "Gipuzkoa", dataVersion, sizeBytes = 0, isShown = true)
}
