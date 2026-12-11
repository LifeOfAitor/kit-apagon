package io.github.lifeofaitor.kitapagon.app

import android.content.Context
import android.net.ConnectivityManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.work.WorkManager
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaStorage
import io.github.lifeofaitor.kitapagon.core.packagedownload.HttpDownloads
import io.github.lifeofaitor.kitapagon.core.packagedownload.MunicipalityListSource
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageStorage
import io.github.lifeofaitor.kitapagon.core.packagedownload.ProvinceDetailsSource
import io.github.lifeofaitor.kitapagon.core.packagedownload.VerifiedDownloader
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackages
import io.github.lifeofaitor.kitapagon.feature.mesh.MeshSession
import io.github.lifeofaitor.kitapagon.feature.packages.EssentialWikipediaUpdateSources
import io.github.lifeofaitor.kitapagon.feature.packages.EssentialWikipediaWorkerFactory
import io.github.lifeofaitor.kitapagon.feature.packages.IndexPublicKey
import io.github.lifeofaitor.kitapagon.feature.packages.InstalledPackagesChanges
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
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

    // The mesh starts off every time the process starts, and its identity and messages live only in memory
    // (decision 0020).
    val meshSession = MeshSession()

    val municipalityListLoader = MunicipalityListLoader { municipalityListSource.fetch() }

    val provinceDetailsLoader = ProvinceDetailsLoader { list, province -> provinceDetailsSource.fetch(list, province) }

    val packageDownloadWorkerFactory =
        PackageDownloadWorkerFactory { target, observer -> packageInstaller.install(target, observer) }

    val packageDownloads: PackageDownloads by lazy {
        WorkManagerPackageDownloads(WorkManager.getInstance(applicationContext), Dispatchers.IO)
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

    // From the first moment of the process, so the mesh screen can say that it closed with the app.
    init {
        val meshOnFile = { applicationContext.preferencesDataStoreFile(MeshOnRecord.FILE_NAME) }
        MeshOnRecord(PreferenceDataStoreFactory.create(scope = applicationScope, produceFile = meshOnFile), meshSession)
            .start(applicationScope)
    }

    // Lazy because WorkManager must not start while the application is still being created.
    private val packageChanges by lazy { InstalledPackagesChanges(packageStorage, packageDownloads, Dispatchers.IO) }

    val installedPackagesChanges: Flow<Any?> get() = packageChanges.changes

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

    val myMunicipalitiesSources by lazy {
        MyMunicipalitiesSources(
            listInstalled = installedPackages::list,
            uninstall = packageChanges::uninstall,
            show = shownMunicipality::show,
            shownPackageId = shownMunicipality.id,
            installedPackagesChanges = installedPackagesChanges,
        )
    }

    companion object {
        // Also used by scripts/install-test-package.sh.
        const val MUNICIPAL_PACKAGES_DIRECTORY = "municipal-packages"
        private const val ESSENTIAL_WIKIPEDIA_DIRECTORY = "wikipedia-esencial"
    }
}
