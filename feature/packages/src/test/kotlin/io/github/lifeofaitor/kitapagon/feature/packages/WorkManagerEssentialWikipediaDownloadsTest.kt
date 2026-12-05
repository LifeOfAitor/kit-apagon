package io.github.lifeofaitor.kitapagon.feature.packages

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class WorkManagerEssentialWikipediaDownloadsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val target =
        DownloadableEssential(essentialWikipedia(generatedOn = "2027-01-02"), listOf("https://example.org/a.zim"))
    private val installed = mutableListOf<DownloadableEssential>()
    private var nextResult: EssentialWikipediaInstall = EssentialWikipediaInstall.Installed(File("a.zim"))
    private val installation =
        EssentialWikipediaInstallation { received, _ ->
            installed += received
            nextResult
        }
    private lateinit var downloads: WorkManagerEssentialWikipediaDownloads

    @Before
    fun startTestWorkManager() {
        val configuration =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .setWorkerFactory(EssentialWikipediaWorkerFactory(installation))
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)
        downloads = WorkManagerEssentialWikipediaDownloads(WorkManager.getInstance(context), Dispatchers.IO)
    }

    @After
    fun closeTheDatabaseOfWorkManager() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun waitsForAConnectionLikeTheUpdateOfAMap() =
        runBlocking {
            val job = downloads.start(target)

            assertEquals(DownloadState.Waiting, downloads.stateOf(job).first())
            val work = WorkManager.getInstance(context).getWorkInfoById(job).get()
            assertEquals(NetworkType.CONNECTED, work?.constraints?.requiredNetworkType)
            assertEquals(emptyList<DownloadableEssential>(), installed)
        }

    @Test
    fun installsTheEssentialWikipediaItWasGivenOnceThereIsAConnection() =
        runBlocking {
            val job = downloads.start(target)

            connect(job)

            assertEquals(DownloadState.Installed, downloads.stateOf(job).first())
            assertEquals(listOf(target), installed)
        }

    @Test
    fun askingAgainFollowsTheJobThatIsWaiting() =
        runBlocking {
            assertEquals(downloads.start(target), downloads.start(target))
        }

    @Test
    fun aFailedDownloadSaysWhyAndCanBeStartedAgain() =
        runBlocking {
            nextResult = EssentialWikipediaInstall.Failed(DownloadFailure.DAMAGED)
            val failed = downloads.start(target)
            connect(failed)

            assertEquals(DownloadState.Failed(DownloadProblem.DAMAGED), downloads.stateOf(failed).first())
            assertNotEquals(failed, downloads.start(target))
        }

    @Test
    fun aJobWithoutAnEssentialWikipediaItCanReadDoesNotDownloadAnything() {
        val worker = workerWith(Data.EMPTY)

        assertEquals(
            ListenableWorker.Result.failure(PackageDownloadWorker.outputOf(DownloadProblem.DAMAGED)),
            worker.doWork(),
        )
        assertEquals(emptyList<DownloadableEssential>(), installed)
    }

    @Test
    fun theNotificationUpToAndroid11SaysWhatIsDownloadedApartFromTheMaps() {
        val foreground = workerWith(EssentialWikipediaWorker.inputOf(target)).getForegroundInfo()

        assertEquals(
            "Descargando la Wikipedia esencial",
            foreground.notification.extras.getString(Notification.EXTRA_TITLE),
        )
        assertEquals(DownloadNotifications.ESSENTIAL_WIKIPEDIA_NOTIFICATION_ID, foreground.notificationId)
    }

    private fun connect(job: UUID) {
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(context)).setAllConstraintsMet(job)
    }

    private fun workerWith(input: Data): EssentialWikipediaWorker =
        TestListenableWorkerBuilder
            .from(context, EssentialWikipediaWorker::class.java)
            .setInputData(input)
            .setWorkerFactory(EssentialWikipediaWorkerFactory(installation))
            .build()
}
