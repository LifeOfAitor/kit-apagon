package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.documents.EssentialTopic
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

sealed interface ArchiveState {
    data object Opening : ArchiveState

    data object Unavailable : ArchiveState

    data class Ready(
        /** The day the articles were taken from the Wikipedia, such as 2026-12-03, when the file says it. */
        val generatedOn: String?,
        val mainPage: ArticleTitle?,
        val index: ArticleIndex,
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
 * Searches the Wikipedia by title, gives its index and keeps which page and article are open. The file stays open
 * while the screen lives.
 */
class WikipediaViewModel(
    private val source: WikipediaSource,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WikipediaState())
    val state: StateFlow<WikipediaState> = mutableState.asStateFlow()
    private var archive: ZimArchive? = null
    private var search: Job? = null

    /** What the reading view loads; set before the state says the archive is ready. */
    var content: WikipediaContent? = null
        private set

    init {
        viewModelScope.launch { openArchive() }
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

    private suspend fun openArchive() {
        val opened = withContext(ioDispatcher) { openedOrNull() }
        if (opened == null) {
            mutableState.update { it.copy(archive = ArchiveState.Unavailable) }
            return
        }
        archive = opened
        content = WikipediaContent(opened)
        val ready = withContext(ioDispatcher) { readyStateOf(opened) }
        mutableState.update { it.copy(archive = ready) }
    }

    private fun openedOrNull(): ZimArchive? =
        try {
            source.open()
        } catch (expectedWithoutAFile: IOException) {
            null
        } catch (expectedForADamagedFile: ZimFormatException) {
            null
        }

    private fun readyStateOf(opened: ZimArchive): ArchiveState =
        try {
            ArchiveState.Ready(
                generatedOn = opened.metadata(DATE_METADATA),
                mainPage = opened.mainPage()?.let(::articleTitleOf),
                index = ArticleIndex.of(opened, topicsOrNone()),
            )
        } catch (expectedForADamagedFile: ZimFormatException) {
            ArchiveState.Unavailable
        }

    // Without its list, the Wikipedia is still searched by title.
    private fun topicsOrNone(): List<EssentialTopic> =
        try {
            EssentialWikipediaList.topicsOf(source.list())
        } catch (expectedWithoutAList: IOException) {
            emptyList()
        } catch (expectedForABrokenList: IllegalArgumentException) {
            emptyList()
        }

    private companion object {
        const val DATE_METADATA = "Date"
        const val MAX_RESULTS = 30
    }
}
