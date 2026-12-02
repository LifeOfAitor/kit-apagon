package io.github.lifeofaitor.kitapagon.core.zim

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/**
 * Searches the articles by the start of their title, with the list that libzim writes at
 * "X/listing/titleOrdered/v1": the index of every front article, ordered by title as UTF-8 bytes. A binary search
 * finds the first title that could match, so a search reads a few dozen entries even in a whole Wikipedia.
 *
 * The order is that of the bytes, so the search tells accents and case apart. It also tries the text with its
 * first letter in upper case, because titles start that way and people often type them in lower case.
 */
internal class TitleIndex(
    private val entries: DirectoryEntries,
    private val listing: ByteArray,
) {
    private val size = listing.size / Int.SIZE_BYTES

    fun search(
        text: String,
        maxResults: Int,
    ): List<ZimEntry> {
        val query = text.trim()
        if (query.isEmpty() || maxResults <= 0) return emptyList()
        val found = LinkedHashMap<Int, ZimEntry>()
        val variants = listOf(query, query.replaceFirstChar { it.titlecase(Locale.ROOT) }).distinct()
        variants.forEach { collect(it.toByteArray(Charsets.UTF_8), found, maxResults) }
        return found.values.toList()
    }

    private fun collect(
        prefix: ByteArray,
        found: MutableMap<Int, ZimEntry>,
        maxResults: Int,
    ) {
        var position = firstNotBefore(prefix)
        while (position < size && found.size < maxResults) {
            val entry = entryAt(position)
            if (!titleOf(entry).startsWith(prefix)) return
            found.putIfAbsent(entry.index, entry)
            position++
        }
    }

    private fun firstNotBefore(prefix: ByteArray): Int {
        var low = 0
        var high = size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (compareBytes(titleOf(entryAt(middle)), prefix) < 0) low = middle + 1 else high = middle
        }
        return low
    }

    private fun entryAt(position: Int): ZimEntry {
        val index = ByteBuffer.wrap(listing, position * Int.SIZE_BYTES, Int.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        return entries.entry(index.getInt())
    }

    private fun titleOf(entry: ZimEntry): ByteArray = entry.title.toByteArray(Charsets.UTF_8)

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
}
