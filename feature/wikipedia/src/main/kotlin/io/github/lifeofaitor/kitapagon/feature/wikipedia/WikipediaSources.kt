package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.documents.EssentialTopic
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import java.io.IOException

/** Where the screen reads the essential Wikipedia, and the approved list whose topics make its index. */
interface WikipediaSource {
    /** Throws IOException or ZimFormatException when there is none or it cannot be read. */
    fun open(): ZimArchive

    /** The text of the approved list (docs/wikipedia-esencial.md). Throws IOException when there is none. */
    fun list(): String
}

/** An open Wikipedia and what the start of the screen shows of it. */
internal class OpenWikipedia(
    val archive: ZimArchive,
    val ready: ArchiveState.Ready,
)

/** Opens [source] and reads its start; null when it cannot be read. */
internal fun openWikipedia(source: WikipediaSource): OpenWikipedia? {
    val archive = readOr(null) { source.open() } ?: return null
    val ready = readOr(null) { readyStateOf(archive, source) }
    if (ready == null) archive.close()
    return ready?.let { OpenWikipedia(archive, it) }
}

private fun readyStateOf(
    archive: ZimArchive,
    source: WikipediaSource,
) = ArchiveState.Ready(
    generatedOn = archive.metadata(DATE_METADATA),
    mainPage = archive.mainPage()?.let(::articleTitleOf),
    index = ArticleIndex.of(archive, topicsOrNone(source)),
    content = WikipediaContent(archive),
)

// Without its list, the Wikipedia is still searched by title.
private fun topicsOrNone(source: WikipediaSource): List<EssentialTopic> =
    try {
        EssentialWikipediaList.topicsOf(source.list())
    } catch (expectedWithoutAList: IOException) {
        emptyList()
    } catch (expectedForABrokenList: IllegalArgumentException) {
        emptyList()
    }

/** The metadata of a ZIM file with the day its articles were taken, such as 2026-12-03. */
internal const val DATE_METADATA = "Date"
