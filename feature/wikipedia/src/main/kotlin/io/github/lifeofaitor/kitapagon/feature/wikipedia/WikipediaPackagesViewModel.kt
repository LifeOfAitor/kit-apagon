package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The optional packages the signed index offers (decision 0022); null when it cannot be read now. */
fun interface WikipediaCatalogue {
    fun load(): List<KiwixCollection>?
}

sealed interface CatalogueState {
    data object Loading : CatalogueState

    data object Unavailable : CatalogueState

    data class Ready(
        val topics: List<CatalogueTopic>,
    ) : CatalogueState {
        companion object {
            /** The collections in the order of the index, each with its flavours. */
            fun of(collections: List<KiwixCollection>) =
                Ready(collections.groupBy { it.title }.map { (title, flavours) -> CatalogueTopic(title, flavours) })
        }
    }
}

/** One collection of Kiwix, such as Medicina, in each flavour it is published. */
data class CatalogueTopic(
    val title: String,
    val collections: List<KiwixCollection>,
)

/** A place to keep packages and the bytes it has free now. */
data class VolumeSpace(
    val id: String,
    val isRemovable: Boolean,
    val freeBytes: Long,
)

/** The download being prepared: what, where, and whether the mobile data may be used. */
data class DownloadChoice(
    val collection: KiwixCollection,
    val volumeId: String,
    val mobileDataAllowed: Boolean,
    /** What is still to download in each place, counting what a cut download already received there. */
    val missingBytes: Map<String, Long>,
) {
    /** Whether it fits in the chosen place and leaves the phone the room it needs. */
    fun fitsIn(volumes: List<VolumeSpace>): Boolean {
        val free = volumes.firstOrNull { it.id == volumeId }?.freeBytes ?: return false
        return free - (missingBytes[volumeId] ?: collection.file.sizeBytes) >= WikipediaPackageStorage.RESERVED_BYTES
    }
}

data class WikipediaPackagesState(
    val catalogue: CatalogueState = CatalogueState.Loading,
    val installed: List<InstalledWikipediaPackage> = emptyList(),
    val volumes: List<VolumeSpace> = emptyList(),
    /** The state of each download the app remembers, by the name of its file. */
    val downloads: Map<String, PackageDownloadState> = emptyMap(),
    val choice: DownloadChoice? = null,
    /** The package the person asked to delete, waiting for the confirmation. */
    val deletion: InstalledWikipediaPackage? = null,
)

/** Lists the optional packages, downloads them where the person chooses and deletes them. */
class WikipediaPackagesViewModel(
    private val catalogue: WikipediaCatalogue,
    private val storage: () -> WikipediaPackageStorage,
    private val downloads: WikipediaPackageDownloads,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WikipediaPackagesState())
    val state: StateFlow<WikipediaPackagesState> = mutableState.asStateFlow()

    init {
        loadCatalogue()
        viewModelScope.launch { refreshStorage() }
        viewModelScope.launch {
            downloads.states.collect { states ->
                mutableState.update { it.copy(downloads = states) }
                refreshStorage()
            }
        }
    }

    fun loadCatalogue() {
        mutableState.update { it.copy(catalogue = CatalogueState.Loading) }
        viewModelScope.launch {
            val collections = withContext(ioDispatcher) { catalogue.load() }
            val loaded = collections?.let(CatalogueState.Ready::of) ?: CatalogueState.Unavailable
            mutableState.update { it.copy(catalogue = loaded) }
        }
    }

    /** Opens the choice of a download, in the place with the most free room. */
    fun choose(collection: KiwixCollection) {
        viewModelScope.launch {
            val current = withContext(ioDispatcher) { storage() }
            val missing =
                withContext(ioDispatcher) {
                    current.volumes.associate {
                        it.id to
                            collection.file.sizeBytes - current.partFileOf(collection, it).length()
                    }
                }
            val roomiest =
                state.value.volumes
                    .maxByOrNull { it.freeBytes }
                    ?.id ?: WikipediaPackageVolumes.PHONE
            mutableState.update {
                it.copy(
                    choice = DownloadChoice(collection, roomiest, mobileDataAllowed = false, missing),
                )
            }
        }
    }

    fun chooseVolume(volumeId: String) = mutableState.update { it.copy(choice = it.choice?.copy(volumeId = volumeId)) }

    fun allowMobileData(allowed: Boolean) =
        mutableState.update { it.copy(choice = it.choice?.copy(mobileDataAllowed = allowed)) }

    /** Closes the dialog that is open, the download or the deletion, without doing anything. */
    fun dismissDialogs() = mutableState.update { it.copy(choice = null, deletion = null) }

    fun startDownload() {
        val choice = state.value.choice?.takeIf { it.fitsIn(state.value.volumes) } ?: return
        mutableState.update { it.copy(choice = null) }
        viewModelScope.launch { downloads.start(choice.collection, choice.volumeId, choice.mobileDataAllowed) }
    }

    fun cancel(collection: KiwixCollection) = downloads.cancel(collection)

    fun askToDelete(installed: InstalledWikipediaPackage) = mutableState.update { it.copy(deletion = installed) }

    fun confirmDeletion() {
        val installed = state.value.deletion ?: return
        mutableState.update { it.copy(deletion = null) }
        viewModelScope.launch {
            withContext(ioDispatcher) { storage().delete(installed) }
            refreshStorage()
        }
    }

    // The places and their free room change with each download, deletion or card put in.
    private suspend fun refreshStorage() {
        val (installed, volumes) =
            withContext(ioDispatcher) {
                val current = storage()
                current.installed() to current.volumes.map { VolumeSpace(it.id, it.isRemovable, it.freeBytes) }
            }
        mutableState.update { it.copy(installed = installed, volumes = volumes) }
    }
}
