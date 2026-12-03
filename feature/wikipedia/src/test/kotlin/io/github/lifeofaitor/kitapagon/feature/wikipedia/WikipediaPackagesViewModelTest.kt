package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// Replacing the main dispatcher is still marked experimental, but it is the documented way to test
// code that runs in viewModelScope.
@OptIn(ExperimentalCoroutinesApi::class)
class WikipediaPackagesViewModelTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val downloads = FakePackageDownloads()
    private var catalogue: List<io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection>? = TEST_CATALOGUE
    private val places by lazy { TestPlaces(temporaryFolder.root) }

    @Before
    fun useTestDispatcherAsMain() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun restoreMainDispatcher() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): WikipediaPackagesViewModel =
        WikipediaPackagesViewModel({ catalogue }, places.storage, downloads, testDispatcher).also { advanceUntilIdle() }

    @Test
    fun groupsTheCatalogueByCollection() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()

            assertEquals(
                CatalogueState.Ready(
                    listOf(
                        CatalogueTopic("Medicina", listOf(MEDICINE, MEDICINE_WITH_PICTURES)),
                        CatalogueTopic("Toda la Wikipedia", listOf(WHOLE_WIKIPEDIA)),
                    ),
                ),
                viewModel.state.value.catalogue,
            )
        }

    @Test
    fun saysWhenTheCatalogueCannotBeReadAndReadsItAgain() =
        runTest(testDispatcher) {
            catalogue = null
            val viewModel = createViewModel()
            assertEquals(CatalogueState.Unavailable, viewModel.state.value.catalogue)

            catalogue = TEST_CATALOGUE
            viewModel.loadCatalogue()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.catalogue is CatalogueState.Ready)
        }

    @Test
    fun offersThePlaceWithTheMostRoomAndOnlyAWifiAtFirst() =
        runTest(testDispatcher) {
            places.cardFreeBytes = 120_000_000_000
            val viewModel = createViewModel()

            viewModel.choose(MEDICINE)
            advanceUntilIdle()

            val choice = checkNotNull(viewModel.state.value.choice)
            assertEquals(WikipediaPackageVolumes.CARD, choice.volumeId)
            assertFalse(choice.mobileDataAllowed)
        }

    @Test
    fun startsTheDownloadWhereThePersonChose() =
        runTest(testDispatcher) {
            places.cardFreeBytes = 120_000_000_000
            val viewModel = createViewModel()
            viewModel.choose(MEDICINE)
            advanceUntilIdle()

            viewModel.chooseVolume(WikipediaPackageVolumes.PHONE)
            viewModel.allowMobileData(true)
            viewModel.startDownload()
            advanceUntilIdle()

            assertEquals(listOf(Triple(MEDICINE, WikipediaPackageVolumes.PHONE, true)), downloads.started)
            assertNull(viewModel.state.value.choice)
        }

    @Test
    fun doesNotStartWhatDoesNotFitLeavingTheRoomOfThePhone() =
        runTest(testDispatcher) {
            places.phoneFreeBytes = WikipediaPackageStorage.RESERVED_BYTES + MEDICINE.file.sizeBytes - 1
            val viewModel = createViewModel()
            viewModel.choose(MEDICINE)
            advanceUntilIdle()

            viewModel.startDownload()
            advanceUntilIdle()

            assertFalse(checkNotNull(viewModel.state.value.choice).fitsIn(viewModel.state.value.volumes))
            assertEquals(emptyList<Any>(), downloads.started)
        }

    @Test
    fun whatACutDownloadReceivedCountsAsDone() =
        runTest(testDispatcher) {
            places.phoneFreeBytes = WikipediaPackageStorage.RESERVED_BYTES + MEDICINE.file.sizeBytes / 2
            val storage = places.storage()
            storage.volumes
                .first()
                .directory
                .mkdirs()
            java.io.RandomAccessFile(storage.partFileOf(MEDICINE, storage.volumes.first()), "rw").use {
                it.setLength(MEDICINE.file.sizeBytes / 2)
            }
            val viewModel = createViewModel()

            viewModel.choose(MEDICINE)
            advanceUntilIdle()

            assertTrue(checkNotNull(viewModel.state.value.choice).fitsIn(viewModel.state.value.volumes))
        }

    @Test
    fun deletesAPackageOnlyAfterTheConfirmation() =
        runTest(testDispatcher) {
            val installed = places.installed(MEDICINE)
            val viewModel = createViewModel()
            assertEquals(listOf(installed), viewModel.state.value.installed)

            viewModel.askToDelete(installed)
            assertEquals(installed, viewModel.state.value.deletion)
            viewModel.confirmDeletion()
            advanceUntilIdle()

            assertEquals(emptyList<Any>(), viewModel.state.value.installed)
            assertFalse(installed.file.exists())
        }

    @Test
    fun followsTheDownloadsAndListsWhatTheyInstall() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            val name = "wikipedia_es_medicine_nopic_2026-10.zim"

            downloads.states.value = mapOf(name to PackageDownloadState.Running(50, 100))
            advanceUntilIdle()
            assertEquals(PackageDownloadState.Running(50, 100), viewModel.state.value.downloads[name])

            val installed = places.installed(MEDICINE)
            downloads.states.value = mapOf(name to PackageDownloadState.Installed)
            advanceUntilIdle()
            assertEquals(listOf(installed), viewModel.state.value.installed)

            viewModel.cancel(MEDICINE)
            assertEquals(listOf(MEDICINE), downloads.cancelled)
        }
}
