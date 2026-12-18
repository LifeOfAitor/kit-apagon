package io.github.lifeofaitor.kitapagon.feature.packages

import android.content.Context
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssentialJson
import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstallObserver
import io.github.lifeofaitor.kitapagon.core.ui.language.inTheLanguageOfTheApp

/** Installs the essential Wikipedia; the EssentialWikipediaInstaller of core:package-download in the app. */
fun interface EssentialWikipediaInstallation {
    fun install(
        target: DownloadableEssential,
        observer: InstallObserver,
    ): EssentialWikipediaInstall
}

/** Downloads and keeps a newer essential Wikipedia in the background, as a map is updated (decision 0022). */
class EssentialWikipediaWorker(
    context: Context,
    parameters: WorkerParameters,
    private val installation: EssentialWikipediaInstallation,
) : Worker(context, parameters) {
    override fun doWork(): Result {
        val target =
            inputData.getString(ESSENTIAL)?.let(DownloadableEssentialJson::parseOrNull)
                ?: return Result.failure(PackageDownloadWorker.outputOf(DownloadProblem.DAMAGED))
        val installed = installation.install(target, DownloadJobProgress(this, ::notificationOf))
        return WorkerOutcome.of(installed, runAttemptCount).asResult()
    }

    override fun getForegroundInfo(): ForegroundInfo = notificationOf(percent = null)

    private fun notificationOf(percent: Int?): ForegroundInfo {
        val context = applicationContext.inTheLanguageOfTheApp()
        return DownloadNotifications(context).foregroundInfo(
            context.getString(R.string.essential_wikipedia_notification_title),
            id,
            percent,
            DownloadNotifications.ESSENTIAL_WIKIPEDIA_NOTIFICATION_ID,
        )
    }

    companion object {
        private const val ESSENTIAL = "essential"

        internal fun inputOf(target: DownloadableEssential): Data =
            Data.Builder().putString(ESSENTIAL, DownloadableEssentialJson.write(target)).build()
    }
}

/** Gives WorkManager the job of the essential Wikipedia with what it needs, wired by hand (decision 0008). */
class EssentialWikipediaWorkerFactory(
    private val installation: EssentialWikipediaInstallation,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == EssentialWikipediaWorker::class.java.name) {
            EssentialWikipediaWorker(appContext, workerParameters, installation)
        } else {
            null
        }
}
