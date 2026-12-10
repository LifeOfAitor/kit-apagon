package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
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
        /** What the reading view loads. */
        val content: WikipediaContent,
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
    val archive: ArchiveState = ArchiveState.Opening,
    val query: String = "",
    val results: List<ArticleTitle> = emptyList(),
    /** The page of the index being looked at, or null for the start. */
    val indexPage: IndexPage? = null,
    /** The path of the article being read, or null while searching. */
    val openArticle: String? = null,
)

/**
 * Searches the essential Wikipedia by title, gives its index and keeps which page and article are open. [essential]
 * gives the newest one on the phone; it is opened once and stays open while the screen lives. [savedState] keeps the
 * search, the page and the article when Android closes the app to free memory.
 */
class WikipediaViewModel(
    private val essential: () -> WikipediaSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(savedState.restoredWikipediaState())
    val state: StateFlow<WikipediaState> = mutableState.asStateFlow()
    private var archive: ZimArchive? = null
    private var search: Job? = null

    init {
        viewModelScope.launch { openArchive() }
    }

    fun search(query: String) {
        change { it.copy(query = query) }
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

    fun showIndexPage(page: IndexPage) = change { it.copy(indexPage = page) }

    fun closeIndexPage() = change { it.copy(indexPage = null) }

    fun open(path: String) = change { it.copy(openArticle = path) }

    fun closeArticle() = change { it.copy(openArticle = null) }

    override fun onCleared() {
        archive?.close()
    }

    private suspend fun openArchive() {
        val opened = withContext(ioDispatcher) { openWikipedia(essential()) }
        if (opened == null) {
            mutableState.update { it.copy(archive = ArchiveState.Unavailable) }
            return
        }
        archive = opened.archive
        mutableState.update { it.copy(archive = opened.ready) }
        // A search that comes back after Android closed the app needs its results again.
        search(mutableState.value.query)
    }

    private fun change(transform: (WikipediaState) -> WikipediaState) {
        savedState.keep(mutableState.updateAndGet(transform))
    }

    private companion object {
        const val MAX_RESULTS = 30
    }
}

// Android keeps only simple values, so the page of the index is kept as the position of a topic or a mark.
private fun SavedStateHandle.restoredWikipediaState() =
    WikipediaState(
        query = get<String>(QUERY).orEmpty(),
        indexPage =
            get<Int>(INDEX_TOPIC)?.let(IndexPage::Topic)
                ?: IndexPage.AllArticles.takeIf { get<Boolean>(ALL_ARTICLES) == true },
        openArticle = get<String>(OPEN_ARTICLE),
    )

private fun SavedStateHandle.keep(state: WikipediaState) {
    set(QUERY, state.query)
    set(INDEX_TOPIC, (state.indexPage as? IndexPage.Topic)?.position)
    set(ALL_ARTICLES, state.indexPage == IndexPage.AllArticles)
    set(OPEN_ARTICLE, state.openArticle)
}

private const val QUERY = "query"
private const val INDEX_TOPIC = "indexTopic"
private const val ALL_ARTICLES = "allArticles"
private const val OPEN_ARTICLE = "openArticle"
