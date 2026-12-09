package io.github.lifeofaitor.kitapagon.feature.packages

import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadProgress
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstallObserver
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * An urgent job that runs only with a connection, tagged with [tags]. Without quota for urgent jobs it runs as a
 * normal one instead of being lost (decision 0017).
 */
internal fun downloadRequestOf(
    worker: Class<out ListenableWorker>,
    input: Data,
    vararg tags: String,
): OneTimeWorkRequest =
    OneTimeWorkRequest
        .Builder(worker)
        .setInputData(input)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, DOWNLOAD_BACKOFF_SECONDS, TimeUnit.SECONDS)
        .apply { tags.forEach(::addTag) }
        .build()

/**
 * The job named [uniqueName] that has not finished, or a new one made by [request]. Waits for the database of
 * WorkManager, so it must run away from the main thread.
 */
internal fun WorkManager.startUnique(
    uniqueName: String,
    request: () -> OneTimeWorkRequest,
): UUID {
    val running = getWorkInfosForUniqueWork(uniqueName).get().firstOrNull { !it.state.isFinished }
    return running?.id ?: request()
        .also { enqueueUniqueWork(uniqueName, ExistingWorkPolicy.KEEP, it).result.get() }
        .id
}

/** What the job tells WorkManager after an attempt. */
internal fun WorkerOutcome.asResult(): ListenableWorker.Result =
    when (this) {
        WorkerOutcome.Success -> {
            ListenableWorker.Result.success()
        }

        WorkerOutcome.Retry -> {
            ListenableWorker.Result.retry()
        }

        is WorkerOutcome.Failure -> {
            ListenableWorker.Result.failure(
                PackageDownloadWorker.outputOf(problem, neededBytes),
            )
        }
    }

/**
 * Tells the screen how far the download of [worker] has gone and, up to Android 11, its notification too, made by
 * [notificationOf] with the percentage. Stops the download when WorkManager stops the job.
 */
internal class DownloadJobProgress(
    private val worker: ListenableWorker,
    private val notificationOf: (percent: Int) -> ForegroundInfo,
) : InstallObserver {
    private val screenThrottle = ProgressThrottle(minimumStepPercent = 1)
    private val notificationThrottle = ProgressThrottle(minimumStepPercent = NOTIFICATION_STEP_PERCENT)

    override fun shouldStop(): Boolean = worker.isStopped

    override fun onProgress(progress: DownloadProgress) {
        screenThrottle.newPercentOrNull(progress)?.let {
            worker.setProgressAsync(PackageDownloadWorker.progressData(progress))
        }
        updateNotification(progress)
    }

    // From Android 12 the urgent job is not a foreground service, and its notification does not exist.
    private fun updateNotification(progress: DownloadProgress) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            notificationThrottle.newPercentOrNull(progress)?.let { worker.setForegroundAsync(notificationOf(it)) }
        }
    }

    private companion object {
        const val NOTIFICATION_STEP_PERCENT = 5
    }
}

private const val DOWNLOAD_BACKOFF_SECONDS = 30L
