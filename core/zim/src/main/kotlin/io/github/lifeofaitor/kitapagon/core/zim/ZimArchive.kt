package io.github.lifeofaitor.kitapagon.core.zim

import java.io.Closeable

/**
 * A ZIM file of Kiwix, read without loading it: its articles and resources by path, its main page, its metadata
 * and a search by title (decision 0022). Anything that breaks the format or the limits of the reader is a
 * [ZimFormatException], never a crash or an unbounded allocation.
 */
class ZimArchive private constructor(
    private val source: ZimSource,
    private val header: ZimHeader,
    private val entries: DirectoryEntries,
    private val clusters: Clusters,
) : Closeable {
    val entryCount: Int get() = header.entries.count

    private val titles: TitleIndex by lazy {
        val listing = entries.find(INDEXES, TITLE_LISTING) as? ZimEntry.Content
        TitleIndex(entries, listing?.let { clusters.blob(it.address) } ?: ByteArray(0))
    }

    /** The article or resource at [path], such as "Hipotermia" or "estilo.css"; null if there is none. */
    fun entry(path: String): ZimEntry? = entries.find(CONTENT, path)

    /** The page the file opens with, or null if it has none. */
    fun mainPage(): ZimEntry.Content? {
        val main = entries.find(WELL_KNOWN, MAIN_PAGE) ?: header.mainPageIndex?.let(entries::entry)
        return main?.let(::resolve)
    }

    /** The entry that holds the content of [entry], following redirects; a loop is a [ZimFormatException]. */
    fun resolve(entry: ZimEntry): ZimEntry.Content {
        var current = entry
        repeat(MAX_REDIRECTS) {
            when (val step = current) {
                is ZimEntry.Content -> return step
                is ZimEntry.Redirect -> current = entries.entry(step.targetIndex)
            }
        }
        throw ZimFormatException("The redirects of ${entry.path} do not end.")
    }

    fun content(entry: ZimEntry): ByteArray = clusters.blob(resolve(entry).address)

    /** A piece of metadata, such as "Title", "Language", "Date", "Creator" or "License"; null if absent. */
    fun metadata(name: String): String? =
        (entries.find(METADATA, name) as? ZimEntry.Content)?.let { String(content(it), Charsets.UTF_8) }

    /**
     * Up to [maxResults] articles whose title, or the title of a redirect to them, starts with [text], each one
     * once and in the order of the titles. The Wikipedia has redirects such as "Hipotension" to "Hipotensión",
     * so without this the same article would appear several times.
     */
    fun searchTitles(
        text: String,
        maxResults: Int,
    ): List<ZimEntry.Content> {
        val wanted = maxResults.coerceIn(0, Int.MAX_VALUE / SEARCH_MARGIN)
        return titles
            .search(text, wanted * SEARCH_MARGIN)
            .map(::resolve)
            .distinctBy { it.index }
            .take(wanted)
    }

    override fun close() = source.close()

    companion object {
        private const val CONTENT = 'C'
        private const val METADATA = 'M'
        private const val WELL_KNOWN = 'W'
        private const val INDEXES = 'X'
        private const val MAIN_PAGE = "mainPage"
        private const val TITLE_LISTING = "listing/titleOrdered/v1"
        private const val MAX_REDIRECTS = 10

        // Redirects take places in the raw results, so the search reads a few more than it returns.
        private const val SEARCH_MARGIN = 3

        /** Opens a ZIM file; the source is closed if the file is refused. */
        fun open(
            source: ZimSource,
            decompressor: ZstdDecompressor,
            limits: ZimLimits = ZimLimits(),
        ): ZimArchive =
            try {
                val header = ZimHeader.read(source)
                val entries = DirectoryEntries(source, header, MimeTypes.read(source, header))
                ZimArchive(source, header, entries, Clusters(source, header, decompressor, limits))
            } catch (refused: ZimFormatException) {
                source.close()
                throw refused
            }
    }
}

/** The MIME types of the file: zero-terminated texts after one another, ending with an empty one. */
internal object MimeTypes {
    // Real files list a dozen types; this leaves ample room and still bounds what a broken file can make us read.
    private const val MAX_BYTES = 64 * 1024

    fun read(
        source: ZimSource,
        header: ZimHeader,
    ): List<String> {
        val length = minOf(MAX_BYTES.toLong(), source.size - header.mimeListPosition).toInt()
        val bytes = source.read(header.mimeListPosition, length)
        val types = mutableListOf<String>()
        var start = 0
        while (start < bytes.size && bytes[start] != ZERO) {
            val end = bytes.indexOfFrom(ZERO, start)
            if (end < 0) throw ZimFormatException("The list of MIME types does not end.")
            types += String(bytes, start, end - start, Charsets.UTF_8)
            start = end + 1
        }
        if (start >= bytes.size) throw ZimFormatException("The list of MIME types does not end.")
        return types
    }

    private fun ByteArray.indexOfFrom(
        value: Byte,
        from: Int,
    ): Int = (from until size).firstOrNull { this[it] == value } ?: -1

    private const val ZERO: Byte = 0
}
