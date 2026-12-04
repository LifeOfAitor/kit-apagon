package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What updating the essential Wikipedia needs from the app, wired by hand (decision 0008). */
class EssentialWikipediaUpdateSources(
    /** The day of the essential Wikipedia the phone reads, such as 2026-12-03. Blocks while it opens the files. */
    val generatedOnThePhone: () -> String?,
    val downloads: EssentialWikipediaDownloads,
)

/** The essential Wikipedia of the phone compared with the one of the latest signed list. */
sealed interface EssentialWikipediaStatus {
    /** Not compared yet: nobody has looked for updates. */
    data object NotCompared : EssentialWikipediaStatus

    /** The phone already reads the newest one, from [generatedOn], or the list has none to offer. */
    data class UpToDate(
        val generatedOn: String?,
    ) : EssentialWikipediaStatus

    /** A newer one, and how its download is going. */
    data class Newer(
        val essential: EssentialWikipedia,
        /** Null until the person asks for it: it is never downloaded by itself (decision 0017). */
        val download: DownloadState? = null,
    ) : EssentialWikipediaStatus
}

/**
 * Offers the essential Wikipedia of the latest signed list when it is newer than the one the phone reads, together
 * with the updates of the municipalities, and downloads it when the person asks (decision 0022).
 */
class EssentialWikipediaUpdates(
    private val sources: EssentialWikipediaUpdateSources,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutableState = MutableStateFlow<EssentialWikipediaStatus>(EssentialWikipediaStatus.NotCompared)
    val state: StateFlow<EssentialWikipediaStatus> = mutableState.asStateFlow()
    private var target: DownloadableEssential? = null
    private var following: Job? = null

    /** Compares the essential Wikipedia of [list] with the one the phone reads. */
    fun offerFrom(list: MunicipalityList) {
        scope.launch {
            val onThePhone = withContext(ioDispatcher) { sources.generatedOnThePhone() }
            val newer =
                DownloadableEssential.of(list)?.takeIf { onThePhone == null || it.essential.generatedOn > onThePhone }
            // The same one offered again keeps how its download is going.
            if (newer == null || newer.essential != (state.value as? EssentialWikipediaStatus.Newer)?.essential) {
                target = newer
                mutableState.value =
                    newer?.let { EssentialWikipediaStatus.Newer(it.essential) }
                        ?: EssentialWikipediaStatus.UpToDate(onThePhone)
            }
        }
    }

    fun update() {
        val offered = target ?: return
        setDownload(DownloadState.Waiting)
        following?.cancel()
        following =
            scope.launch {
                val job = sources.downloads.start(offered)
                sources.downloads
                    .stateOf(job)
                    .filterNotNull()
                    .collect(::setDownload)
            }
    }

    private fun setDownload(download: DownloadState) =
        mutableState.update { (it as? EssentialWikipediaStatus.Newer)?.copy(download = download) ?: it }
}
