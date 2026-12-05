package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.io.IOException

/** What the reading view receives for an address. */
sealed interface WikipediaResponse {
    class Found(
        val mimeType: String,
        val charset: String?,
        val bytes: ByteArray,
    ) : WikipediaResponse

    /** An address of the archive with no entry, such as an article that is not in the essential Wikipedia. */
    data object Missing : WikipediaResponse

    /** Any other address: nothing outside the archive is ever loaded (decision 0022). */
    data object Refused : WikipediaResponse
}

/**
 * Serves the entries of the archive to the reading view, which asks from several threads; the archive allows it.
 * The view may still ask after the screen closed the file, and gets nothing.
 */
class WikipediaContent(
    private val archive: ZimArchive,
) {
    // Read on the first request, which comes from a thread of the view and not from the main one.
    private val hidesPicturePlaceholders by lazy { archive.leavesOutPictures() }

    fun respond(url: String): WikipediaResponse {
        val path = WikipediaAddresses.pathOf(url) ?: return WikipediaResponse.Refused
        return try {
            archive.entry(path)?.let(archive::resolve)?.let { entry ->
                val (mimeType, charset) = contentTypeOf(entry.mimeType)
                WikipediaResponse.Found(mimeType, charset, bytesToServe(archive.content(entry), mimeType))
            } ?: WikipediaResponse.Missing
        } catch (expectedForDamagedEntries: ZimFormatException) {
            WikipediaResponse.Missing
        } catch (expectedOnceTheScreenClosedTheFile: IOException) {
            WikipediaResponse.Missing
        }
    }

    private fun bytesToServe(
        bytes: ByteArray,
        mimeType: String,
    ): ByteArray = if (mimeType == HTML && hidesPicturePlaceholders) PicturePlaceholders.hiddenIn(bytes) else bytes

    private companion object {
        const val HTML = "text/html"
    }
}

/** The type and the character set of an entry. mwoffliner writes types such as "text/html; charset=iso-8859-1",
 * and its texts are otherwise UTF-8. */
internal fun contentTypeOf(mimeType: String): Pair<String, String?> {
    val type = mimeType.substringBefore(';').trim()
    val charset = mimeType.substringAfter("charset=", missingDelimiterValue = "").trim().ifEmpty { null }
    return type to (charset ?: "utf-8".takeIf { type.startsWith("text/") })
}
