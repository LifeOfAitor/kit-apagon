package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.documents.EssentialTopic
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.io.IOException

/** Which Wikipedia is being read: the essential one the app carries, or a package downloaded from Kiwix. */
sealed interface WikipediaKind {
    data object Essential : WikipediaKind

    data class Package(
        val collection: KiwixCollection,
        val volumeId: String,
    ) : WikipediaKind
}

/** Where the screen reads a Wikipedia and, for the essential one, the approved list whose topics make its index. */
interface WikipediaSource {
    val kind: WikipediaKind

    /** Throws IOException or ZimFormatException when there is none or it cannot be read. */
    fun open(): ZimArchive

    /** The text of the approved list (docs/wikipedia-esencial.md). Throws IOException when there is none. */
    fun list(): String
}

/** The Wikipedias the phone has: the essential one first, then the downloaded packages. */
fun interface WikipediaShelf {
    fun sources(): List<WikipediaSource>
}

/**
 * A package downloaded from Kiwix, read where it was kept. It has no list of topics: it is searched by title. Two of
 * them are equal when they are the same file, so the screen knows the one it is reading when it reads the shelf again.
 */
data class PackageWikipediaSource(
    private val installed: InstalledWikipediaPackage,
) : WikipediaSource {
    override val kind = WikipediaKind.Package(installed.collection, installed.volumeId)

    override fun open(): ZimArchive = ZimArchive.open(FileZimSource(installed.file), ZstdJniDecompressor)

    override fun list(): String = throw IOException("A package of Kiwix has no list of topics.")
}

/** An open Wikipedia and what the start of the screen shows of it. */
internal class OpenWikipedia(
    val archive: ZimArchive,
    val ready: ArchiveState.Ready,
)

/** Opens [source] and reads its start; null when it cannot be read. */
internal fun openWikipedia(source: WikipediaSource): OpenWikipedia? {
    val archive = openedOrNull(source) ?: return null
    return try {
        OpenWikipedia(
            archive,
            ArchiveState.Ready(
                generatedOn = archive.metadata(DATE_METADATA),
                mainPage = archive.mainPage()?.let(::articleTitleOf),
                index = ArticleIndex.of(archive, topicsOrNone(source)),
                kind = source.kind,
            ),
        )
    } catch (expectedForADamagedFile: ZimFormatException) {
        archive.close()
        null
    }
}

private fun openedOrNull(source: WikipediaSource): ZimArchive? =
    try {
        source.open()
    } catch (expectedWithoutAFile: IOException) {
        null
    } catch (expectedForADamagedFile: ZimFormatException) {
        null
    }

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
