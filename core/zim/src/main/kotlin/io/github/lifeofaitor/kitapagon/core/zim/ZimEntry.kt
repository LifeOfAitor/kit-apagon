package io.github.lifeofaitor.kitapagon.core.zim

/**
 * One entry of a ZIM file: an article, a resource such as a picture or a style sheet, a piece of metadata, or a
 * redirect to another entry. Since version 6.1 the articles and their resources are in namespace "C", the
 * metadata in "M", the well-known entries such as the main page in "W" and the indexes in "X".
 */
sealed class ZimEntry {
    /** Its position in the list of entries, which is ordered by namespace and path. */
    abstract val index: Int
    abstract val namespace: Char
    abstract val path: String

    /** The title shown to people; the path when the file gives none. */
    abstract val title: String

    class Content internal constructor(
        override val index: Int,
        override val namespace: Char,
        override val path: String,
        override val title: String,
        val mimeType: String,
        internal val address: BlobAddress,
    ) : ZimEntry()

    /** Where the content is: the cluster and the position of its blob inside it. */
    internal class BlobAddress(
        val cluster: Int,
        val blob: Int,
    )

    class Redirect internal constructor(
        override val index: Int,
        override val namespace: Char,
        override val path: String,
        override val title: String,
        internal val targetIndex: Int,
    ) : ZimEntry()
}
