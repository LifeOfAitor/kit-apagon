package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimEntry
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

/** Opens the Wikipedia the screen reads; the app gives the essential one it carries. */
fun interface WikipediaOpener {
    /** Throws IOException or ZimFormatException when there is none or it cannot be read. */
    fun open(): ZimArchive
}

data class ArticleTitle(
    val title: String,
    val path: String,
)

sealed interface ArchiveState {
    data object Opening : ArchiveState

    data object Unavailable : ArchiveState

    data class Ready(
        /** The day the articles were taken from the Wikipedia, such as 2026-12-03, when the file says it. */
        val generatedOn: String?,
        val mainPage: ArticleTitle?,
    ) : ArchiveState
}

data class WikipediaState(
    val archive: ArchiveState = ArchiveState.Opening,
    val query: String = "",
    val results: List<ArticleTitle> = emptyList(),
    /** The path of the article being read, or null while searching. */
    val openArticle: String? = null,
)

/** Searches the Wikipedia by title and keeps which article is open. The file stays open while the screen lives. */
class WikipediaViewModel(
    private val opener: WikipediaOpener,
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
                        withContext(
                            ioDispatcher,
                        ) { titlesFor(opened, query) }
                    }
                mutableState.update { it.copy(results = results) }
            }
    }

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
            opener.open()
        } catch (expectedWithoutAFile: IOException) {
            null
        } catch (expectedForADamagedFile: ZimFormatException) {
            null
        }

    private fun readyStateOf(opened: ZimArchive): ArchiveState =
        try {
            ArchiveState.Ready(opened.metadata(DATE_METADATA), opened.mainPage()?.let(::titleOf))
        } catch (expectedForADamagedFile: ZimFormatException) {
            ArchiveState.Unavailable
        }

    // A damaged title list gives no results instead of closing the screen.
    private fun titlesFor(
        opened: ZimArchive,
        query: String,
    ): List<ArticleTitle> =
        try {
            opened.searchTitles(query, MAX_RESULTS).map(::titleOf)
        } catch (expectedForADamagedFile: ZimFormatException) {
            emptyList()
        }

    private fun titleOf(entry: ZimEntry.Content) = ArticleTitle(entry.title.ifBlank { entry.path }, entry.path)

    private companion object {
        const val DATE_METADATA = "Date"
        const val MAX_RESULTS = 30
    }
}
