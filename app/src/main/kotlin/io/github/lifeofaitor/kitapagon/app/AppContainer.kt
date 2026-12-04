package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.net.ConnectivityManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.work.WorkManager
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaStorage
import io.github.lifeofaitor.kitapagon.core.packagedownload.HttpDownloads
import io.github.lifeofaitor.kitapagon.core.packagedownload.MunicipalityListFetch
import io.github.lifeofaitor.kitapagon.core.packagedownload.MunicipalityListSource
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageStorage
import io.github.lifeofaitor.kitapagon.core.packagedownload.ProvinceDetailsSource
import io.github.lifeofaitor.kitapagon.core.packagedownload.VerifiedDownloader
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackages
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSession
import io.github.lifeofaitor.kitapagon.feature.packages.EssentialWikipediaUpdateSources
import io.github.lifeofaitor.kitapagon.feature.packages.EssentialWikipediaWorkerFactory
import io.github.lifeofaitor.kitapagon.feature.packages.IndexPublicKey
import io.github.lifeofaitor.kitapagon.feature.packages.MunicipalityListLoader
import io.github.lifeofaitor.kitapagon.feature.packages.MyMunicipalitiesSources
import io.github.lifeofaitor.kitapagon.feature.packages.NetworkAccess
import io.github.lifeofaitor.kitapagon.feature.packages.PackageDownloadWorkerFactory
import io.github.lifeofaitor.kitapagon.feature.packages.PackageDownloads
import io.github.lifeofaitor.kitapagon.feature.packages.ProvinceDetailsLoader
import io.github.lifeofaitor.kitapagon.feature.packages.UpdateSources
import io.github.lifeofaitor.kitapagon.feature.packages.WorkManagerEssentialWikipediaDownloads
import io.github.lifeofaitor.kitapagon.feature.packages.WorkManagerPackageDownloads
import io.github.lifeofaitor.kitapagon.feature.wikipedia.BundledEssentialWikipedia
import io.github.lifeofaitor.kitapagon.feature.wikipedia.EssentialWikipedias
import io.github.lifeofaitor.kitapagon.feature.wikipedia.StorageWikipediaPackageInstallation
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaCatalogue
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaPackageDownloads
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaPackageVolumes
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WikipediaPackageWorkerFactory
import io.github.lifeofaitor.kitapagon.feature.wikipedia.WorkManagerWikipediaPackageDownloads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

/**
 * Creates the objects the screens and the background jobs share, once per process. Dependencies are
 * wired by hand (decision 0008), and the ones that use the network are only created when first used.
 */
class AppContainer(
    private val applicationContext: Context,
) {
    private val packagesDirectory = File(applicationContext.filesDir, MUNICIPAL_PACKAGES_DIRECTORY)
    private val httpDownloads by lazy { HttpDownloads() }
    private val packageStorage = PackageStorage(packagesDirectory)
    private val packageInstaller by lazy { PackageInstaller(packageStorage, VerifiedDownloader(httpDownloads)) }
    private val municipalityListSource by lazy { MunicipalityListSource(httpDownloads, IndexPublicKey.load()) }
    private val provinceDetailsSource by lazy { ProvinceDetailsSource(httpDownloads) }

    val installedPackages = InstalledPackages(packagesDirectory)

    // Only in memory: the mesh starts off every time the process starts (decision 0020).
    val meshSession = MeshSession()

    val municipalityListLoader = MunicipalityListLoader { municipalityListSource.fetch() }

    val provinceDetailsLoader = ProvinceDetailsLoader { list, province -> provinceDetailsSource.fetch(list, province) }

    val packageDownloadWorkerFactory =
        PackageDownloadWorkerFactory { target, observer -> packageInstaller.install(target, observer) }

    val packageDownloads: PackageDownloads by lazy {
        WorkManagerPackageDownloads(WorkManager.getInstance(applicationContext), Dispatchers.IO)
    }

    // The places are read each time, because an SD card can be put in or taken out (decision 0022).
    val wikipediaPackageStorage: () -> WikipediaPackageStorage = {
        WikipediaPackageStorage(WikipediaPackageVolumes.of(applicationContext))
    }

    val wikipediaPackageWorkerFactory =
        WikipediaPackageWorkerFactory(
            StorageWikipediaPackageInstallation(wikipediaPackageStorage) { storage ->
                WikipediaPackageInstaller(storage, VerifiedDownloader(httpDownloads))
            },
        )

    // The packages come with the signed list of municipalities, so only a list signed by the project offers any.
    val wikipediaCatalogue =
        WikipediaCatalogue {
            (municipalityListSource.fetch() as? MunicipalityListFetch.Valid)?.list?.wikipedia?.collections
        }

    val wikipediaPackageDownloads: WikipediaPackageDownloads by lazy {
        WorkManagerWikipediaPackageDownloads(WorkManager.getInstance(applicationContext), Dispatchers.IO)
    }

    // Lives as long as the process: what is saved in it is never cut by leaving a screen.
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val shownMunicipality =
        ShownMunicipality(
            PreferenceDataStoreFactory.create(scope = applicationScope) {
                applicationContext.preferencesDataStoreFile(ShownMunicipality.FILE_NAME)
            },
            applicationScope,
        )

    /**
     * Emits once when the packages can be listed, after putting back any package whose replacement
     * was cut and discarding the downloads nobody will finish, and again each time a download
     * installs one. If WorkManager failed, the map would still show what is installed.
     */
    val installedPackagesChanges: Flow<Any?> =
        flow {
            packageStorage.finishInterruptedOperations()
            packageDownloads.packagesBeingDownloaded()?.let(packageStorage::discardDownloadsExcept)
            emit(Unit)
            packageDownloads.installedCount.catch { }.collect { installed -> emit(installed) }
        }.flowOn(Dispatchers.IO)

    val networkAccess = NetworkAccess(applicationContext.getSystemService(ConnectivityManager::class.java))

    private val essentialWikipediaStorage =
        EssentialWikipediaStorage(File(applicationContext.filesDir, ESSENTIAL_WIKIPEDIA_DIRECTORY))

    // The one the app carries and, after an update, the one downloaded with the municipality (decision 0022).
    val essentialWikipedias =
        EssentialWikipedias(BundledEssentialWikipedia(applicationContext.assets), essentialWikipediaStorage)

    private val essentialWikipediaInstaller by lazy {
        EssentialWikipediaInstaller(essentialWikipediaStorage, VerifiedDownloader(httpDownloads))
    }

    val essentialWikipediaWorkerFactory =
        EssentialWikipediaWorkerFactory { target, observer -> essentialWikipediaInstaller.install(target, observer) }

    private val essentialWikipediaDownloads by lazy {
        WorkManagerEssentialWikipediaDownloads(WorkManager.getInstance(applicationContext), Dispatchers.IO)
    }

    val updateSources by lazy {
        UpdateSources(
            municipalityListLoader,
            provinceDetailsLoader,
            packageDownloads,
            EssentialWikipediaUpdateSources({ essentialWikipedias.newest().generatedOn }, essentialWikipediaDownloads),
        )
    }

    val myMunicipalitiesSources =
        MyMunicipalitiesSources(
            listInstalled = installedPackages::list,
            uninstall = packageStorage::uninstall,
            show = shownMunicipality::show,
            shownPackageId = shownMunicipality.id,
            installedPackagesChanges = installedPackagesChanges,
        )

    companion object {
        // Also used by scripts/install-test-package.sh.
        const val MUNICIPAL_PACKAGES_DIRECTORY = "municipal-packages"
        private const val ESSENTIAL_WIKIPEDIA_DIRECTORY = "wikipedia-esencial"
    }
}
