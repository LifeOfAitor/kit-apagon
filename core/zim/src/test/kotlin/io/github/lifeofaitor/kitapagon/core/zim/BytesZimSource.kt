package io.github.lifeofaitor.kitapagon.core.zim

/** A ZIM file kept in memory, to try damaged copies of the test file. */
class BytesZimSource(
    private val bytes: ByteArray,
) : ZimSource {
    override val size: Long = bytes.size.toLong()

    override fun read(
        position: Long,
        length: Int,
    ): ByteArray {
        checkRange(position, length, size)
        return bytes.copyOfRange(position.toInt(), position.toInt() + length)
    }

    override fun close() = Unit
}
