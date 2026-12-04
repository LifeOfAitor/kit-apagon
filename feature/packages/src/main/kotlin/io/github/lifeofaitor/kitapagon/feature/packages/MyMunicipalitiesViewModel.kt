package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackage
import io.github.lifeofaitor.kitapagon.core.packageformat.PackageId
import io.github.lifeofaitor.kitapagon.core.packageformat.shownPackage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A municipality downloaded on the phone, as the list shows it. */
data class InstalledMunicipality(
    val id: PackageId,
    /** The official name, or the identifier of a package installed by hand. */
    val name: String,
    val provinceName: String?,
    /** Date of the data, such as 2026-12-02; null for a package installed by hand. */
    val dataVersion: String?,
    val sizeBytes: Long,
    val isShown: Boolean,
)

data class MyMunicipalitiesState(
    /** Null while the list is read. */
    val municipalities: List<InstalledMunicipality>? = null,
    /** The municipality the person asked to delete, until they confirm or cancel. */
    val pendingDeletion: InstalledMunicipality? = null,
    val deletionFailed: Boolean = false,
    /** A newer essential Wikipedia, found when looking for updates, and how its download is going. */
    val essentialWikipediaUpdate: EssentialWikipediaUpdate? = null,
)

/** The things the list needs from the app, wired by hand (decision 0008). */
class MyMunicipalitiesSources(
    val listInstalled: () -> List<InstalledPackage>,
    val uninstall: (PackageId) -> Boolean,
    val show: (PackageId) -> Unit,
    val shownPackageId: Flow<PackageId?>,
    val installedPackagesChanges: Flow<Any?>,
)

/**
 * The municipalities downloaded on the phone: which one the map shows, deleting the ones that are no longer
 * needed and updating them, together with the essential Wikipedia (decisions 0017 and 0022).
 */
class MyMunicipalitiesViewModel(
    private val sources: MyMunicipalitiesSources,
    updateSources: UpdateSources,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(MyMunicipalitiesState())
    val state: StateFlow<MyMunicipalitiesState> = mutableState.asStateFlow()

    private val updates = MunicipalityUpdates(updateSources, viewModelScope, ioDispatcher)
    val updatesState: StateFlow<UpdatesState> = updates.state

    private val essentialWikipediaUpdates =
        EssentialWikipediaUpdates(updateSources.essentialWikipedia, viewModelScope, ioDispatcher)

    // Changes after each deletion, so the list is read again.
    private val deletions = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(sources.installedPackagesChanges, sources.shownPackageId, deletions) { _, shownId, _ -> shownId }
                .collectLatest { shownId ->
                    val municipalities =
                        withContext(ioDispatcher) { municipalitiesOf(sources.listInstalled(), shownId) }
                    mutableState.update { it.copy(municipalities = municipalities) }
                }
        }
        offerTheEssentialWikipediaOfEachList()
        showTheEssentialWikipediaUpdate()
    }

    fun show(municipality: InstalledMunicipality) = sources.show(municipality.id)

    fun checkForUpdates() = updates.checkForUpdates()

    fun update(municipality: InstalledMunicipality) = updates.update(municipality.id)

    fun updateEssentialWikipedia() = essentialWikipediaUpdates.update()

    fun askToDelete(municipality: InstalledMunicipality) =
        mutableState.update { it.copy(pendingDeletion = municipality, deletionFailed = false) }

    fun cancelDeletion() = mutableState.update { it.copy(pendingDeletion = null) }

    fun confirmDeletion() {
        val municipality = state.value.pendingDeletion ?: return
        mutableState.update { it.copy(pendingDeletion = null) }
        viewModelScope.launch {
            val deleted = withContext(ioDispatcher) { sources.uninstall(municipality.id) }
            mutableState.update { it.copy(deletionFailed = !deleted) }
            deletions.update { it + 1 }
        }
    }

    // Each search for updates downloads a new list, the only thing compared with the essential Wikipedia.
    private fun offerTheEssentialWikipediaOfEachList() {
        viewModelScope.launch {
            updates.state
                .mapNotNull { (it.check as? UpdateCheck.Checked)?.list }
                .distinctUntilChanged { previous, latest -> previous === latest }
                .collect(essentialWikipediaUpdates::offerFrom)
        }
    }

    private fun showTheEssentialWikipediaUpdate() {
        viewModelScope.launch {
            essentialWikipediaUpdates.state.collect { update ->
                mutableState.update { it.copy(essentialWikipediaUpdate = update) }
            }
        }
    }

    private fun municipalitiesOf(
        installed: List<InstalledPackage>,
        shownId: PackageId?,
    ): List<InstalledMunicipality> {
        val shown = installed.shownPackage(shownId)
        return installed.map { installedPackage ->
            InstalledMunicipality(
                id = installedPackage.id,
                name = installedPackage.info?.names?.official ?: installedPackage.id.value,
                provinceName = installedPackage.info?.provinceName,
                dataVersion = installedPackage.info?.dataVersion,
                sizeBytes = installedPackage.mapFile.length() + installedPackage.placesFile.length(),
                isShown = installedPackage == shown,
            )
        }
    }
}
