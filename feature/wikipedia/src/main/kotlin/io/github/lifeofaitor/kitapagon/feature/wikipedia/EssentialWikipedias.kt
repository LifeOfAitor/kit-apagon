package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.EssentialWikipediaStorage
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.io.File
import java.io.IOException

/** The essential Wikipedia downloaded with an update; its index comes from the approved list the app carries. */
data class DownloadedEssentialWikipedia(
    val file: File,
    private val carried: WikipediaSource,
) : WikipediaSource {
    override val kind = WikipediaKind.Essential

    override fun open(): ZimArchive = ZimArchive.open(FileZimSource(file), ZstdJniDecompressor)

    override fun list(): String = carried.list()
}

/** A Wikipedia and the day its articles were taken, as its file says; null when the file does not say it. */
data class DatedWikipedia(
    val source: WikipediaSource,
    val generatedOn: String?,
)

/**
 * The essential Wikipedias the phone has: the one the app carries and the one downloaded with an update. The newest
 * is the one read (decision 0022). A downloaded one that is not the newest, because the app was updated since or the
 * file cannot be read, is deleted.
 */
class EssentialWikipedias(
    private val carried: WikipediaSource,
    private val storage: EssentialWikipediaStorage,
    private val generatedOnOf: (WikipediaSource) -> String? = ::generatedOnOrNull,
) {
    /** Blocks while it opens each file to read its date. */
    fun newest(): DatedWikipedia {
        val downloaded = storage.downloaded().map { DownloadedEssentialWikipedia(it, carried) }
        // The one the app carries goes first, so it is the one kept when both are from the same day.
        val newest =
            (listOf(carried) + downloaded)
                .map { DatedWikipedia(it, generatedOnOf(it)) }
                .maxWith(compareBy(nullsFirst()) { it.generatedOn })
        downloaded.filter { it != newest.source }.forEach { storage.delete(it.file) }
        return newest
    }
}

/** The day the articles of [source] were taken, as its file says; null when it does not say or cannot be read. */
internal fun generatedOnOrNull(source: WikipediaSource): String? =
    try {
        source.open().use { it.metadata(DATE_METADATA) }
    } catch (expectedWithoutAFile: IOException) {
        null
    } catch (expectedForADamagedFile: ZimFormatException) {
        null
    }
