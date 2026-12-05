package io.github.lifeofaitor.kitapagon.feature.packages

import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadablePackage
import io.github.lifeofaitor.kitapagon.core.packagedownload.ProvinceDetailsFetch
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** What updating needs from the app, wired by hand (decision 0008). */
class UpdateSources(
    val listLoader: MunicipalityListLoader,
    val detailsLoader: ProvinceDetailsLoader,
    val downloads: PackageDownloads,
    val essentialWikipedia: EssentialWikipediaUpdateSources,
)

sealed interface UpdateCheck {
    data object NotChecked : UpdateCheck

    data object Checking : UpdateCheck

    /** The latest signed list: its date says which municipalities have newer data. */
    data class Checked(
        val list: MunicipalityList,
    ) : UpdateCheck

    data class Failed(
        val problem: ListProblem,
    ) : UpdateCheck
}

/** The update of one municipality, from its details to its installation. */
sealed interface MunicipalityUpdate {
    data object Preparing : MunicipalityUpdate

    data class Downloading(
        val download: DownloadState,
    ) : MunicipalityUpdate

    data object Unavailable : MunicipalityUpdate
}

data class UpdatesState(
    val check: UpdateCheck = UpdateCheck.NotChecked,
    val updates: Map<PackageId, MunicipalityUpdate> = emptyMap(),
) {
    /** True when the latest list is newer than the data of [municipality]; never updates by itself. */
    fun hasNewerDataFor(municipality: InstalledMunicipality): Boolean {
        val latest = (check as? UpdateCheck.Checked)?.list?.dataVersion ?: return false
        return municipality.dataVersion == null || municipality.dataVersion < latest
    }
}

/**
 * Looks for newer data only when the person asks, downloading just the signed list, and updates the
 * municipalities the person chooses (decision 0017). The new data replaces the old at once.
 */
class MunicipalityUpdates(
    private val sources: UpdateSources,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutableState = MutableStateFlow(UpdatesState())
    val state: StateFlow<UpdatesState> = mutableState.asStateFlow()

    // A new attempt stops following the previous one, so an old failure never hides the new progress.
    private val following = mutableMapOf<PackageId, Job>()

    fun checkForUpdates() {
        mutableState.update { it.copy(check = UpdateCheck.Checking) }
        scope.launch {
            val check =
                when (val listState = withContext(ioDispatcher) { listStateOf(sources.listLoader.load()) }) {
                    is ListState.Ready -> UpdateCheck.Checked(listState.list)
                    is ListState.Unavailable -> UpdateCheck.Failed(listState.problem)
                    ListState.Loading -> UpdateCheck.NotChecked
                }
            mutableState.update { it.copy(check = check) }
        }
    }

    fun update(id: PackageId) {
        val list = (state.value.check as? UpdateCheck.Checked)?.list ?: return
        setUpdate(id, MunicipalityUpdate.Preparing)
        following[id]?.cancel()
        following[id] =
            scope.launch {
                val target = withContext(ioDispatcher) { targetOf(list, id) }
                if (target == null) {
                    setUpdate(id, MunicipalityUpdate.Unavailable)
                } else {
                    follow(id, sources.downloads.start(target))
                }
            }
    }

    // Once installed, the list shows the new date and no longer offers the update.
    private suspend fun follow(
        id: PackageId,
        job: UUID,
    ) {
        sources.downloads
            .stateOf(job)
            .filterNotNull()
            .takeWhile { it != DownloadState.Installed }
            .collect { download -> setUpdate(id, MunicipalityUpdate.Downloading(download)) }
        mutableState.update { it.copy(updates = it.updates - id) }
    }

    private fun targetOf(
        list: MunicipalityList,
        id: PackageId,
    ): DownloadablePackage? {
        val province = list.municipalities.firstOrNull { it.id == id }?.let(list::provinceOf) ?: return null
        val details = sources.detailsLoader.load(list, province) as? ProvinceDetailsFetch.Valid
        return details?.details?.packages?.firstOrNull { it.id == id }?.let {
            DownloadablePackage.of(
                list,
                province,
                it,
            )
        }
    }

    private fun setUpdate(
        id: PackageId,
        update: MunicipalityUpdate,
    ) = mutableState.update { it.copy(updates = it.updates + (id to update)) }
}
