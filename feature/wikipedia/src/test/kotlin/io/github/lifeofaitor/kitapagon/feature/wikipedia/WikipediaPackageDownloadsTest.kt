package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WikipediaPackageDownloadsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val medicine = collection("medicine", "Medicina")
    private val history = collection("history", "Historia")
    private val installed = mutableListOf<Pair<KiwixCollection, String>>()
    private var nextResult: WikipediaInstall =
        WikipediaInstall.Installed(
            InstalledWikipediaPackage(medicine, File("x.zim"), "telefono"),
        )
    private val installation =
        WikipediaPackageInstallation { collection, volumeId, _ ->
            installed += collection to volumeId
            nextResult
        }
    private lateinit var downloads: WorkManagerWikipediaPackageDownloads

    @Before
    fun startTestWorkManager() {
        val configuration =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .setWorkerFactory(WikipediaPackageWorkerFactory(installation))
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)
        downloads = WorkManagerWikipediaPackageDownloads(WorkManager.getInstance(context), Dispatchers.IO)
    }

    @After
    fun closeTheDatabaseOfWorkManager() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun waitsForAWifiUnlessMobileDataIsAllowed() =
        runBlocking {
            downloads.start(medicine, "telefono", mobileDataAllowed = false)
            downloads.start(history, "tarjeta", mobileDataAllowed = true)

            assertEquals(NetworkType.UNMETERED, workOf(medicine).constraints.requiredNetworkType)
            assertEquals(NetworkType.CONNECTED, workOf(history).constraints.requiredNetworkType)
            assertEquals(
                mapOf(
                    "wikipedia_es_medicine_nopic_2026-10.zim" to PackageDownloadState.Waiting,
                    "wikipedia_es_history_nopic_2026-10.zim" to PackageDownloadState.Waiting,
                ),
                downloads.states.first(),
            )
            assertEquals(emptyList<Any>(), installed)
        }

    @Test
    fun downloadsToTheChosenPlaceOnceItsNetworkIsThere() =
        runBlocking {
            downloads.start(medicine, "tarjeta", mobileDataAllowed = false)

            connect(medicine)

            assertEquals(listOf(medicine to "tarjeta"), installed)
            assertEquals(
                PackageDownloadState.Installed,
                downloads.states.first()["wikipedia_es_medicine_nopic_2026-10.zim"],
            )
        }

    @Test
    fun choosingThePackageAgainKeepsTheJobThatIsWaiting() =
        runBlocking {
            downloads.start(medicine, "telefono", mobileDataAllowed = false)
            val first = workOf(medicine).id

            downloads.start(medicine, "telefono", mobileDataAllowed = true)

            assertEquals(first, workOf(medicine).id)
        }

    @Test
    fun aFailedDownloadSaysWhyAndCanBeStartedAgain() =
        runBlocking {
            nextResult = WikipediaInstall.Failed(DownloadFailure.DAMAGED)
            downloads.start(medicine, "telefono", mobileDataAllowed = false)
            connect(medicine)
            assertEquals(
                PackageDownloadState.Failed(PackageProblem.DAMAGED),
                downloads.states.first()["wikipedia_es_medicine_nopic_2026-10.zim"],
            )

            downloads.start(medicine, "telefono", mobileDataAllowed = false)

            assertEquals(
                PackageDownloadState.Waiting,
                downloads.states.first()["wikipedia_es_medicine_nopic_2026-10.zim"],
            )
        }

    @Test
    fun aCancelledDownloadIsReportedAsCancelled() =
        runBlocking {
            downloads.start(medicine, "telefono", mobileDataAllowed = false)

            downloads.cancel(medicine)

            assertEquals(
                PackageDownloadState.Cancelled,
                downloads.states.first()["wikipedia_es_medicine_nopic_2026-10.zim"],
            )
        }

    @Test
    fun theJobRetriesWhatMayWorkLater() {
        val cases = listOf(WikipediaInstall.Stopped to 0, WikipediaInstall.Failed(DownloadFailure.NETWORK) to 0)

        cases.forEach { (result, attempt) ->
            nextResult = result
            assertEquals(result.toString(), ListenableWorker.Result.retry(), workerFor(medicine, attempt).doWork())
        }
    }

    @Test
    fun theJobGivesUpOnWhatWouldOnlySpendDataAgain() {
        val cases =
            listOf(
                Triple(WikipediaInstall.Failed(DownloadFailure.NETWORK), 4, PackageProblem.NO_CONNECTION),
                Triple(WikipediaInstall.Failed(DownloadFailure.DAMAGED), 0, PackageProblem.DAMAGED),
                Triple(WikipediaInstall.Failed(DownloadFailure.STORAGE), 0, PackageProblem.STORAGE),
                Triple(WikipediaInstall.NoRoom, 0, PackageProblem.NO_ROOM),
            )

        cases.forEach { (result, attempt, problem) ->
            nextResult = result
            assertEquals(
                result.toString(),
                ListenableWorker.Result.failure(WikipediaPackageWorker.outputOf(problem)),
                workerFor(medicine, attempt).doWork(),
            )
        }
    }

    @Test
    fun aJobWithoutAPackageItCanReadDownloadsNothing() {
        assertEquals(
            ListenableWorker.Result.failure(WikipediaPackageWorker.outputOf(PackageProblem.SERVER)),
            workerWith(Data.EMPTY).doWork(),
        )
        assertEquals(emptyList<Any>(), installed)
    }

    @Test
    fun theNotificationNamesThePackage() {
        val notification =
            workerWith(
                WikipediaPackageWorker.inputOf(medicine, "telefono"),
            ).getForegroundInfo().notification

        assertEquals("Descargando la Wikipedia: Medicina", notification.extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun theProgressAndTheProblemKeepTheirValuesThroughWorkManager() {
        assertEquals(
            PackageDownloadState.Running(250, 1_000),
            WikipediaPackageWorker.progressOf(WikipediaPackageWorker.progressData(250, 1_000)),
        )
        assertEquals(null, WikipediaPackageWorker.progressOf(Data.EMPTY))
        assertEquals(
            PackageProblem.NO_ROOM,
            WikipediaPackageWorker.problemOf(WikipediaPackageWorker.outputOf(PackageProblem.NO_ROOM)),
        )
        assertEquals(PackageProblem.SERVER, WikipediaPackageWorker.problemOf(Data.EMPTY))
    }

    private fun workOf(collection: KiwixCollection): WorkInfo =
        WorkManager
            .getInstance(context)
            .getWorkInfosForUniqueWork(WorkManagerWikipediaPackageDownloads.uniqueNameOf(collection))
            .get()
            .single()

    private fun connect(collection: KiwixCollection) {
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(context)).setAllConstraintsMet(workOf(collection).id)
    }

    private fun workerFor(
        collection: KiwixCollection,
        attempt: Int,
    ) = workerWith(WikipediaPackageWorker.inputOf(collection, "telefono"), attempt)

    private fun workerWith(
        input: Data,
        attempt: Int = 0,
    ): WikipediaPackageWorker =
        TestListenableWorkerBuilder
            .from(context, WikipediaPackageWorker::class.java)
            .setInputData(input)
            .setRunAttemptCount(attempt)
            .setWorkerFactory(WikipediaPackageWorkerFactory(installation))
            .build()

    private fun collection(
        topic: String,
        title: String,
    ) = KiwixCollection(
        topic,
        title,
        KiwixFlavour.NOPIC,
        "2026-10",
        RemoteFile(
            "https://download.kiwix.org/zim/wikipedia/wikipedia_es_${topic}_nopic_2026-10.zim",
            1_000,
            "a".repeat(64),
        ),
    )
}
