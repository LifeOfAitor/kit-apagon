package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ArchiveState {
    data object Opening : ArchiveState

    data object Unavailable : ArchiveState

    data class Ready(
        /** The day the articles were taken from the Wikipedia, such as 2026-12-03, when the file says it. */
        val generatedOn: String?,
        val mainPage: ArticleTitle?,
        val index: ArticleIndex,
        val kind: WikipediaKind,
    ) : ArchiveState
}

/** A page of the index the screen shows instead of its start. */
sealed interface IndexPage {
    data class Topic(
        val position: Int,
    ) : IndexPage

    data object AllArticles : IndexPage
}

data class WikipediaState(
    /** The Wikipedias the phone has, the essential one first, and the position of the one being read. */
    val shelf: List<WikipediaKind> = emptyList(),
    val reading: Int = 0,
    val archive: ArchiveState = ArchiveState.Opening,
    val query: String = "",
    val results: List<ArticleTitle> = emptyList(),
    /** The page of the index being looked at, or null for the start. */
    val indexPage: IndexPage? = null,
    /** The path of the article being read, or null while searching. */
    val openArticle: String? = null,
)

/**
 * Searches the Wikipedia by title, gives its index and keeps which page and article are open. The file stays open
 * while the screen lives.
 */
class WikipediaViewModel(
    private val shelf: WikipediaShelf,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WikipediaState())
    val state: StateFlow<WikipediaState> = mutableState.asStateFlow()
    private var sources: List<WikipediaSource> = emptyList()
    private var archive: ZimArchive? = null
    private var search: Job? = null

    /** What the reading view loads; set before the state says the archive is ready. */
    var content: WikipediaContent? = null
        private set

    init {
        viewModelScope.launch {
            sources = withContext(ioDispatcher) { shelf.sources() }
            mutableState.update { it.copy(shelf = sources.map(WikipediaSource::kind)) }
            sources.firstOrNull()?.let { openArchive(it) }
                ?: mutableState.update { it.copy(archive = ArchiveState.Unavailable) }
        }
    }

    /** Reads another Wikipedia of the shelf, from its start; the one being read is closed. */
    fun read(position: Int) {
        if (position == state.value.reading && state.value.archive !is ArchiveState.Unavailable) return
        switchTo(position)
    }

    /**
     * Reads again which Wikipedias the phone has, as on coming back from a download or a deletion. A package that is
     * gone stops being read, and the essential one is opened instead.
     */
    fun refreshShelf() {
        // Before the first reading of the shelf there is nothing to compare with.
        if (state.value.shelf.isEmpty()) return
        viewModelScope.launch {
            val found = withContext(ioDispatcher) { shelf.sources() }
            val readingKind = state.value.shelf.getOrNull(state.value.reading)
            val position = found.indexOfFirst { it.kind == readingKind }
            sources = found
            mutableState.update {
                it.copy(
                    shelf = found.map(WikipediaSource::kind),
                    reading = position.coerceAtLeast(0),
                )
            }
            if (position < 0) switchTo(0)
        }
    }

    private fun switchTo(position: Int) {
        val source = sources.getOrNull(position) ?: return
        search?.cancel()
        archive?.close()
        archive = null
        content = null
        mutableState.update { WikipediaState(shelf = it.shelf, reading = position) }
        viewModelScope.launch { openArchive(source) }
    }

    fun search(query: String) {
        mutableState.update { it.copy(query = query) }
        search?.cancel()
        val opened = archive ?: return
        search =
            viewModelScope.launch {
                val results =
                    if (query.isBlank()) {
                        emptyList()
                    } else {
                        withContext(ioDispatcher) { opened.titlesStartingWith(query, MAX_RESULTS) }
                    }
                mutableState.update { it.copy(results = results) }
            }
    }

    fun showIndexPage(page: IndexPage) = mutableState.update { it.copy(indexPage = page) }

    fun closeIndexPage() = mutableState.update { it.copy(indexPage = null) }

    fun open(path: String) = mutableState.update { it.copy(openArticle = path) }

    fun closeArticle() = mutableState.update { it.copy(openArticle = null) }

    override fun onCleared() {
        archive?.close()
    }

    private suspend fun openArchive(source: WikipediaSource) {
        val opened = withContext(ioDispatcher) { openWikipedia(source) }
        if (opened == null) {
            mutableState.update { it.copy(archive = ArchiveState.Unavailable) }
            return
        }
        archive = opened.archive
        content = WikipediaContent(opened.archive)
        mutableState.update { it.copy(archive = opened.ready) }
    }

    private companion object {
        const val MAX_RESULTS = 30
    }
}
