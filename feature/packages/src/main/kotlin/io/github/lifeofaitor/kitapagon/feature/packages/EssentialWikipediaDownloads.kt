package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.work.WorkManager
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

/** The download of a newer essential Wikipedia, which goes on in the background even with the app closed. */
interface EssentialWikipediaDownloads {
    /** The job that installs [target]: the one already running, or a new one. */
    suspend fun start(target: DownloadableEssential): UUID

    /** Null once the job no longer exists. */
    fun stateOf(job: UUID): Flow<DownloadState?>
}

/** One urgent job at a time that runs only with a connection, like the update of a map (decision 0017). */
class WorkManagerEssentialWikipediaDownloads(
    private val workManager: WorkManager,
    private val ioDispatcher: CoroutineDispatcher,
) : EssentialWikipediaDownloads {
    override suspend fun start(target: DownloadableEssential): UUID =
        withContext(ioDispatcher) {
            val input = EssentialWikipediaWorker.inputOf(target)
            workManager.startUnique(UNIQUE_NAME) {
                downloadRequestOf(EssentialWikipediaWorker::class.java, input, UNIQUE_NAME)
            }
        }

    override fun stateOf(job: UUID): Flow<DownloadState?> =
        workManager.getWorkInfoByIdFlow(job).map { work -> work?.let { WorkManagerPackageDownloads.stateOf(it) } }

    private companion object {
        // Not the tag of the maps: the map is drawn again each time one of those finishes.
        const val UNIQUE_NAME = "essential-wikipedia-download"
    }
}
