package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packagedownload.MunicipalityListFetch
import io.github.lifeofaitor.kitapagon.core.packagedownload.ProvinceDetailsFetch
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackageInfoWriter
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackages
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.installedPackageInfo
import io.github.lifeofaitor.kitapagon.core.packageformat.municipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.provinceDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// Replacing the main dispatcher is still marked experimental, but it is the documented way to test
// code that runs in viewModelScope.
@OptIn(ExperimentalCoroutinesApi::class)
class UpdatesViewModelTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val january = essentialWikipedia(generatedOn = "2027-01-02")
    private val latestList =
        municipalityList(wikipedia = WikipediaIndex(january)).copy(dataVersion = "2027-01-02")
    private val packageDownloads = FakePackageDownloads()
    private val essentialDownloads = FakeEssentialWikipediaDownloads()
    private val installations = MutableStateFlow(0)

    @Before
    fun useTestDispatcherAsMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun listsTheMunicipalitiesWithTheDateOfTheirDataAndComparesNothingYet() =
        runTest(testDispatcher) {
            installIrun()

            val viewModel = createViewModel().also { advanceUntilIdle() }

            assertEquals(
                listOf("2026-12-01"),
                viewModel.state.value.municipalities
                    ?.map { it.dataVersion },
            )
            assertEquals(EssentialWikipediaStatus.NotCompared, viewModel.state.value.essentialWikipedia)
            assertEquals(UpdateCheck.NotChecked, viewModel.state.value.municipalityUpdates.check)
        }

    @Test
    fun oneSearchComparesTheMunicipalitiesAndTheEssentialWikipediaWithoutDownloadingAnything() =
        runTest(testDispatcher) {
            installIrun()
            val viewModel = createViewModel().also { advanceUntilIdle() }

            viewModel.checkForUpdates()
            advanceUntilIdle()

            val irun = checkNotNull(viewModel.state.value.municipalities).single()
            assertTrue(
                viewModel.state.value.municipalityUpdates
                    .hasNewerDataFor(irun),
            )
            assertEquals(EssentialWikipediaStatus.Newer(january), viewModel.state.value.essentialWikipedia)
            assertEquals(emptyList<Any>(), packageDownloads.started)
            assertEquals(emptyList<Any>(), essentialDownloads.started)
        }

    @Test
    fun updatesOnlyWhatThePersonChooses() =
        runTest(testDispatcher) {
            installIrun()
            val viewModel = createViewModel().also { advanceUntilIdle() }
            viewModel.checkForUpdates()
            advanceUntilIdle()

            viewModel.updateEssentialWikipedia()
            advanceUntilIdle()
            assertEquals(listOf(DownloadableEssential.of(latestList)), essentialDownloads.started)
            assertEquals(emptyList<Any>(), packageDownloads.started)

            viewModel.update(checkNotNull(viewModel.state.value.municipalities).single())
            advanceUntilIdle()
            assertEquals(listOf("ES-20045"), packageDownloads.started.map { it.info.id.value })
        }

    @Test
    fun readsTheMunicipalitiesAgainAfterAnInstallation() =
        runTest(testDispatcher) {
            val viewModel = createViewModel().also { advanceUntilIdle() }
            assertEquals(emptyList<InstalledMunicipality>(), viewModel.state.value.municipalities)

            installIrun()
            installations.value++
            advanceUntilIdle()

            assertEquals(
                listOf("Irun"),
                viewModel.state.value.municipalities
                    ?.map { it.name },
            )
        }

    private fun createViewModel(): UpdatesViewModel {
        val installedPackages = InstalledPackages(temporaryFolder.root)
        return UpdatesViewModel(
            installedPackages::list,
            installations,
            UpdateSources(
                listLoader = { MunicipalityListFetch.Valid(latestList) },
                detailsLoader = {
                    _,
                    _,
                    ->
                    ProvinceDetailsFetch.Valid(provinceDetails().copy(dataVersion = "2027-01-02"))
                },
                downloads = packageDownloads,
                essentialWikipedia = essentialWikipediaSources("2026-12-03", essentialDownloads),
            ),
            testDispatcher,
        )
    }

    private fun installIrun() {
        val directory = File(temporaryFolder.root, "ES-20045").apply { mkdirs() }
        File(directory, InstalledPackages.UNVERSIONED_MAP_FILE_NAME).writeBytes(ByteArray(100))
        File(directory, InstalledPackages.PLACES_FILE_NAME).writeBytes(ByteArray(10))
        File(
            directory,
            InstalledPackages.INFO_FILE_NAME,
        ).writeText(InstalledPackageInfoWriter.write(installedPackageInfo()))
    }
}
