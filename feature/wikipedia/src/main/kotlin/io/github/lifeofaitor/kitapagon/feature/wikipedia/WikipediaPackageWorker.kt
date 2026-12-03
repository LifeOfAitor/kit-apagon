package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.Context
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection

/** Why a package could not be downloaded. */
enum class PackageProblem {
    NO_CONNECTION,
    SERVER,
    DAMAGED,
    STORAGE,
    NO_ROOM,
}

/**
 * Downloads one optional package in the background (decision 0022). It can take hours, so it runs as a foreground
 * service with its notification while the system allows it; when the system stops it, what arrived is kept and the
 * next attempt resumes from there.
 */
class WikipediaPackageWorker(
    context: Context,
    parameters: WorkerParameters,
    private val installation: WikipediaPackageInstallation,
) : Worker(context, parameters) {
    private val collection: KiwixCollection? by lazy {
        inputData.getString(COLLECTION)?.let(WikipediaPackageStorage::collectionOf)
    }

    override fun doWork(): Result {
        val target = collection
        val volumeId = inputData.getString(VOLUME)
        if (target == null || volumeId == null) return Result.failure(outputOf(PackageProblem.SERVER))
        keepRunningInTheForeground(target)
        return resultOf(installation.install(target, volumeId, ProgressReporter(target)))
    }

    override fun getForegroundInfo(): ForegroundInfo =
        WikipediaDownloadNotifications(
            applicationContext,
        ).foregroundInfo(collection?.title.orEmpty(), id, percent = null)

    // Not waited for: from Android 12 the system may refuse a foreground service started from the background, as on a
    // retry, and the job then runs as a normal one, stopped after some minutes and resumed later.
    private fun keepRunningInTheForeground(target: KiwixCollection) {
        setForegroundAsync(WikipediaDownloadNotifications(applicationContext).foregroundInfo(target.title, id, null))
    }

    private fun resultOf(installed: WikipediaInstall): Result =
        when (installed) {
            is WikipediaInstall.Installed -> Result.success()
            WikipediaInstall.Stopped -> Result.retry()
            WikipediaInstall.NoRoom -> Result.failure(outputOf(PackageProblem.NO_ROOM))
            is WikipediaInstall.Failed -> afterFailure(installed.failure)
        }

    // A cut connection or a busy server is tried again a few times; a damaged file or a phone that cannot write would
    // only spend data again.
    private fun afterFailure(failure: DownloadFailure): Result {
        val problem =
            when (failure) {
                DownloadFailure.NETWORK -> PackageProblem.NO_CONNECTION
                DownloadFailure.SERVER -> PackageProblem.SERVER
                DownloadFailure.DAMAGED -> PackageProblem.DAMAGED
                DownloadFailure.STORAGE -> PackageProblem.STORAGE
            }
        val isTemporary = failure == DownloadFailure.NETWORK || failure == DownloadFailure.SERVER
        return if (isTemporary &&
            runAttemptCount + 1 < MAXIMUM_ATTEMPTS
        ) {
            Result.retry()
        } else {
            Result.failure(outputOf(problem))
        }
    }

    private inner class ProgressReporter(
        private val target: KiwixCollection,
    ) : DownloadObserver {
        private var reportedPercent = -1

        override fun shouldStop(): Boolean = isStopped

        // Each report writes to the database of WorkManager, so only a new percentage is reported.
        override fun onProgress(
            receivedBytes: Long,
            totalBytes: Long,
        ) {
            val percent = (receivedBytes * FULL_PERCENT / totalBytes.coerceAtLeast(1)).toInt()
            if (percent == reportedPercent) return
            reportedPercent = percent
            setProgressAsync(progressData(receivedBytes, totalBytes))
            setForegroundAsync(
                WikipediaDownloadNotifications(applicationContext).foregroundInfo(target.title, id, percent),
            )
        }
    }

    companion object {
        const val COLLECTION = "collection"
        const val VOLUME = "volume"
        private const val RECEIVED_BYTES = "received_bytes"
        private const val TOTAL_BYTES = "total_bytes"
        private const val PROBLEM = "problem"
        private const val FULL_PERCENT = 100

        // With the waits of WorkManager doubling from 30 seconds, five attempts cover about eight minutes.
        private const val MAXIMUM_ATTEMPTS = 5

        internal fun inputOf(
            collection: KiwixCollection,
            volumeId: String,
        ): Data =
            Data
                .Builder()
                .putString(COLLECTION, WikipediaPackageStorage.describe(collection))
                .putString(VOLUME, volumeId)
                .build()

        internal fun progressData(
            receivedBytes: Long,
            totalBytes: Long,
        ): Data =
            Data
                .Builder()
                .putLong(RECEIVED_BYTES, receivedBytes)
                .putLong(TOTAL_BYTES, totalBytes)
                .build()

        internal fun progressOf(data: Data): PackageDownloadState.Running? =
            data.getLong(TOTAL_BYTES, 0).takeIf { it > 0 }?.let { total ->
                PackageDownloadState.Running(data.getLong(RECEIVED_BYTES, 0), total)
            }

        internal fun outputOf(problem: PackageProblem): Data = Data.Builder().putString(PROBLEM, problem.name).build()

        internal fun problemOf(data: Data): PackageProblem =
            PackageProblem.entries.firstOrNull { it.name == data.getString(PROBLEM) } ?: PackageProblem.SERVER
    }
}

/** Gives WorkManager the download job of the packages with what it needs, wired by hand (decision 0008). */
class WikipediaPackageWorkerFactory(
    private val installation: WikipediaPackageInstallation,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == WikipediaPackageWorker::class.java.name) {
            WikipediaPackageWorker(appContext, workerParameters, installation)
        } else {
            null
        }
}
