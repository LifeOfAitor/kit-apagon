package io.github.lifeofaitor.kitapagon.core.zim

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Decompresses a whole zstd frame; the app gives the Android implementation and the tests the computer one. */
fun interface ZstdDecompressor {
    /** The bytes of the frame, or null if it is malformed or would be larger than [maxBytes]. */
    fun decompress(
        compressed: ByteArray,
        maxBytes: Int,
    ): ByteArray?
}

/**
 * How much memory the reader may use. libzim fills clusters up to about 2 MB, but a cluster may hold one bigger
 * blob, such as the title list of a whole Wikipedia (8 MB for 2 million articles), so the limit leaves room.
 */
class ZimLimits(
    val maxClusterBytes: Int = DEFAULT_MAX_CLUSTER_BYTES,
) {
    private companion object {
        const val DEFAULT_MAX_CLUSTER_BYTES = 32 * 1024 * 1024
    }
}

/**
 * Reads blobs from the clusters of a ZIM file. A compressed cluster is decompressed whole, and the last two are
 * kept, because a page and its style sheet often share one; from an uncompressed cluster, which usually holds
 * pictures, only the blob asked for is read.
 */
internal class Clusters(
    private val source: ZimSource,
    private val header: ZimHeader,
    private val decompressor: ZstdDecompressor,
    private val limits: ZimLimits,
) {
    private val recent =
        object : LinkedHashMap<Int, ByteArray>(CACHED_CLUSTERS + 1, LOAD_FACTOR, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ByteArray>?): Boolean =
                size > CACHED_CLUSTERS
        }

    @Synchronized
    fun blob(address: ZimEntry.BlobAddress): ByteArray {
        val cluster = address.cluster
        val blob = address.blob
        val (start, end) = bounds(cluster)
        val info = source.read(start, 1)[0].toInt()
        val offsetSize = if (info and EXTENDED != 0) Long.SIZE_BYTES else Int.SIZE_BYTES
        return when (info and COMPRESSION) {
            NONE -> uncompressedBlob(start + 1, end, offsetSize, blob)
            ZSTD -> blobIn(decoded(cluster, start, end), offsetSize, blob)
            else -> throw ZimFormatException("Cluster $cluster uses a compression this reader does not support.")
        }
    }

    // A cluster ends where the next one starts; the last one ends at the checksum.
    private fun bounds(cluster: Int): Pair<Long, Long> {
        if (cluster !in 0 until header.clusters.count) throw ZimFormatException("There is no cluster $cluster.")
        val count = if (cluster + 1 < header.clusters.count) 2 else 1
        val position = header.clusters.positionOf(cluster)
        val pointers = ByteBuffer.wrap(source.read(position, count * Long.SIZE_BYTES)).order(ByteOrder.LITTLE_ENDIAN)
        val start = pointers.getLong()
        val end = if (count == 2) pointers.getLong() else header.checksumPosition
        if (start < ZimHeader.SIZE || end <= start || end > source.size) {
            throw ZimFormatException("Cluster $cluster lies outside the file.")
        }
        return start to end
    }

    private fun decoded(
        cluster: Int,
        start: Long,
        end: Long,
    ): ByteArray =
        recent.getOrPut(cluster) {
            val compressedSize = end - start - 1
            if (compressedSize > limits.maxClusterBytes) throw ZimFormatException("Cluster $cluster is too large.")
            val compressed = source.read(start + 1, compressedSize.toInt())
            decompressor.decompress(compressed, limits.maxClusterBytes)
                ?: throw ZimFormatException("Cluster $cluster is malformed or too large once decompressed.")
        }

    private fun blobIn(
        data: ByteArray,
        offsetSize: Int,
        blob: Int,
    ): ByteArray {
        val (from, to) =
            blobRange(data.size.toLong(), offsetSize, blob) { position, length ->
                checkRange(position, length, data.size.toLong())
                data.copyOfRange(position.toInt(), position.toInt() + length)
            }
        return data.copyOfRange(from.toInt(), to.toInt())
    }

    private fun uncompressedBlob(
        dataStart: Long,
        end: Long,
        offsetSize: Int,
        blob: Int,
    ): ByteArray {
        val (from, to) =
            blobRange(end - dataStart, offsetSize, blob) { position, length ->
                checkRange(position, length, end - dataStart)
                source.read(dataStart + position, length)
            }
        if (to - from > limits.maxClusterBytes) throw ZimFormatException("Blob $blob is too large.")
        return source.read(dataStart + from, (to - from).toInt())
    }

    /**
     * Where [blob] starts and ends inside data of [dataSize] bytes. The data opens with one offset per blob plus
     * one, so the first offset says how many blobs there are.
     */
    private fun blobRange(
        dataSize: Long,
        offsetSize: Int,
        blob: Int,
        read: (position: Long, length: Int) -> ByteArray,
    ): Pair<Long, Long> {
        val blobCount = offset(read(0, offsetSize), offsetSize) / offsetSize - 1
        if (blob < 0 || blob >= blobCount) throw ZimFormatException("There is no blob $blob in its cluster.")
        val pair = read(blob.toLong() * offsetSize, 2 * offsetSize)
        val from = offset(pair.copyOfRange(0, offsetSize), offsetSize)
        val to = offset(pair.copyOfRange(offsetSize, 2 * offsetSize), offsetSize)
        if (from < 0 || to < from || to > dataSize) throw ZimFormatException("Blob $blob lies outside its cluster.")
        return from to to
    }

    private fun offset(
        bytes: ByteArray,
        offsetSize: Int,
    ): Long {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return if (offsetSize == Long.SIZE_BYTES) buffer.getLong() else buffer.getInt().toLong() and UNSIGNED_INT
    }

    private companion object {
        const val COMPRESSION = 0x0F
        const val EXTENDED = 0x10
        const val NONE = 1
        const val ZSTD = 5
        const val CACHED_CLUSTERS = 2
        const val LOAD_FACTOR = 0.75f
        const val UNSIGNED_INT = 0xFFFFFFFFL
    }
}
