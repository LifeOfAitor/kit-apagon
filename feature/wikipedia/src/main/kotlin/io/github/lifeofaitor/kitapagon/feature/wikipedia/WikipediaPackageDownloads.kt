package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** What the screen shows for the download of a package. */
sealed interface PackageDownloadState {
    /** Waiting for its turn or for the network it may use, such as a Wi-Fi. */
    data object Waiting : PackageDownloadState

    data class Running(
        val receivedBytes: Long,
        val totalBytes: Long,
    ) : PackageDownloadState

    data object Installed : PackageDownloadState

    data class Failed(
        val problem: PackageProblem,
    ) : PackageDownloadState

    data object Cancelled : PackageDownloadState
}

/** Starts, follows and cancels the downloads of the optional packages, identified by the name of their file. */
interface WikipediaPackageDownloads {
    /** Only through a Wi-Fi unless [mobileDataAllowed] (decision 0022). */
    suspend fun start(
        collection: KiwixCollection,
        volumeId: String,
        mobileDataAllowed: Boolean,
    )

    fun cancel(collection: KiwixCollection)

    /** The latest state of each download the app remembers, by the name of its file. */
    val states: Flow<Map<String, PackageDownloadState>>
}

/** One job per package, kept until it finishes, which waits for its network and resumes after any stop. */
class WorkManagerWikipediaPackageDownloads(
    private val workManager: WorkManager,
    private val ioDispatcher: CoroutineDispatcher,
) : WikipediaPackageDownloads {
    // Waits for the database of WorkManager, so it runs away from the main thread.
    override suspend fun start(
        collection: KiwixCollection,
        volumeId: String,
        mobileDataAllowed: Boolean,
    ) = withContext(ioDispatcher) {
        val name = uniqueNameOf(collection)
        val running = workManager.getWorkInfosForUniqueWork(name).get().any { !it.state.isFinished }
        if (!running) {
            workManager
                .enqueueUniqueWork(
                    name,
                    ExistingWorkPolicy.REPLACE,
                    requestFor(collection, volumeId, mobileDataAllowed),
                ).result
                .get()
        }
    }

    override fun cancel(collection: KiwixCollection) {
        workManager.cancelUniqueWork(uniqueNameOf(collection))
    }

    override val states: Flow<Map<String, PackageDownloadState>> =
        workManager.getWorkInfosByTagFlow(TAG).map { works ->
            works
                .mapNotNull { work -> fileNameOfTags(work.tags)?.let { it to work } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, jobs) -> stateOf(jobs.firstOrNull { !it.state.isFinished } ?: jobs.last()) }
        }

    private fun requestFor(
        collection: KiwixCollection,
        volumeId: String,
        mobileDataAllowed: Boolean,
    ): OneTimeWorkRequest =
        OneTimeWorkRequest
            .Builder(WikipediaPackageWorker::class.java)
            .setInputData(WikipediaPackageWorker.inputOf(collection, volumeId))
            .setConstraints(
                Constraints
                    .Builder()
                    .setRequiredNetworkType(if (mobileDataAllowed) NetworkType.CONNECTED else NetworkType.UNMETERED)
                    .build(),
            ).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .addTag(TAG)
            .addTag(FILE_TAG_PREFIX + WikipediaPackageStorage.fileNameOf(collection))
            .build()

    companion object {
        private const val TAG = "wikipedia-package"
        private const val FILE_TAG_PREFIX = "wikipedia-package-file:"
        private const val BACKOFF_SECONDS = 30L

        internal fun uniqueNameOf(collection: KiwixCollection): String =
            "$TAG-${WikipediaPackageStorage.fileNameOf(collection)}"

        private fun fileNameOfTags(tags: Set<String>): String? =
            tags.firstOrNull { it.startsWith(FILE_TAG_PREFIX) }?.removePrefix(FILE_TAG_PREFIX)

        internal fun stateOf(work: WorkInfo): PackageDownloadState =
            when (work.state) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> {
                    PackageDownloadState.Waiting
                }

                WorkInfo.State.RUNNING -> {
                    WikipediaPackageWorker.progressOf(work.progress)
                        ?: PackageDownloadState.Waiting
                }

                WorkInfo.State.SUCCEEDED -> {
                    PackageDownloadState.Installed
                }

                WorkInfo.State.FAILED -> {
                    PackageDownloadState.Failed(WikipediaPackageWorker.problemOf(work.outputData))
                }

                WorkInfo.State.CANCELLED -> {
                    PackageDownloadState.Cancelled
                }
            }
    }
}
