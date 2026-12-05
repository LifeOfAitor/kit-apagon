package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.packageformat.InstalledPackage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The downloaded data the screen of updates compares with the latest signed list. */
data class UpdatesScreenState(
    /** Null while the list is read. */
    val municipalities: List<InstalledMunicipality>? = null,
    val essentialWikipedia: EssentialWikipediaStatus = EssentialWikipediaStatus.NotCompared,
)

/**
 * Looks for newer data of everything the phone downloaded, only when the person asks: the municipalities and the
 * essential Wikipedia. Each one is updated only when the person chooses it (decisions 0017 and 0022).
 */
class UpdatesViewModel(
    private val listInstalled: () -> List<InstalledPackage>,
    installedPackagesChanges: Flow<Any?>,
    updateSources: UpdateSources,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(UpdatesScreenState())
    val state: StateFlow<UpdatesScreenState> = mutableState.asStateFlow()

    private val municipalityUpdates = MunicipalityUpdates(updateSources, viewModelScope, ioDispatcher)
    val municipalityUpdatesState: StateFlow<UpdatesState> = municipalityUpdates.state

    private val essentialWikipediaUpdates =
        EssentialWikipediaUpdates(updateSources.essentialWikipedia, viewModelScope, ioDispatcher)

    init {
        listMunicipalities(installedPackagesChanges)
        offerTheEssentialWikipediaOfEachList()
        showTheEssentialWikipediaStatus()
    }

    fun checkForUpdates() = municipalityUpdates.checkForUpdates()

    fun update(municipality: InstalledMunicipality) = municipalityUpdates.update(municipality.id)

    fun updateEssentialWikipedia() = essentialWikipediaUpdates.update()

    // Read again after each installation, so an updated municipality shows its new date.
    private fun listMunicipalities(installedPackagesChanges: Flow<Any?>) {
        viewModelScope.launch {
            installedPackagesChanges.collectLatest {
                val municipalities = withContext(ioDispatcher) { listInstalled().asMunicipalities(shownId = null) }
                mutableState.update { it.copy(municipalities = municipalities) }
            }
        }
    }

    // Each search for updates downloads a new list, the only thing compared with the essential Wikipedia.
    private fun offerTheEssentialWikipediaOfEachList() {
        viewModelScope.launch {
            municipalityUpdates.state
                .mapNotNull { (it.check as? UpdateCheck.Checked)?.list }
                .distinctUntilChanged { previous, latest -> previous === latest }
                .collect(essentialWikipediaUpdates::offerFrom)
        }
    }

    private fun showTheEssentialWikipediaStatus() {
        viewModelScope.launch {
            essentialWikipediaUpdates.state.collect { status ->
                mutableState.update { it.copy(essentialWikipedia = status) }
            }
        }
    }
}
