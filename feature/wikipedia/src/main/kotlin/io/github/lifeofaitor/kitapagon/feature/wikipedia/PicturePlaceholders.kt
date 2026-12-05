package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.io.IOException

/**
 * An archive without pictures, like the essential Wikipedia (decision 0022), keeps in place of each picture an empty
 * frame of its size, so an article could start with a third of the screen blank. Its pages get a style that hides
 * those frames: the boxes of the pictures, the galleries and any placeholder left.
 */
internal object PicturePlaceholders {
    // The tag Kiwix uses for an archive written without pictures; mwoffliner writes it with the "nopic" format.
    private const val PICTURES_LEFT_OUT = "_pictures:no"
    private const val END_OF_HEAD = "</head>"

    const val HIDING_STYLE =
        "<style id=\"picture-placeholders-hidden\">" +
            "figure[typeof^=\"mw:File\"],ul.gallery,div.tmulti,img[src^=\"data:image/svg+xml\"]" +
            "{display:none!important}</style>"

    /** Whether the Tags metadata of an archive, such as "wikipedia;_pictures:no", says it has no pictures. */
    fun areLeftOut(tags: String?): Boolean = tags?.split(';')?.any { it.trim() == PICTURES_LEFT_OUT } == true

    /** The page with the hiding style at the end of its head; a page without a head stays as it is. */
    fun hiddenIn(page: ByteArray): ByteArray {
        // ISO-8859-1 gives one character per byte, so the position is the same in the bytes, whatever the charset.
        val endOfHead = String(page, Charsets.ISO_8859_1).indexOf(END_OF_HEAD)
        if (endOfHead < 0) return page
        return page.copyOfRange(0, endOfHead) + HIDING_STYLE.toByteArray(Charsets.US_ASCII) +
            page.copyOfRange(endOfHead, page.size)
    }
}

/** Whether the archive says it has no pictures. A damaged archive keeps its frames: they do no harm. */
internal fun ZimArchive.leavesOutPictures(): Boolean =
    try {
        PicturePlaceholders.areLeftOut(metadata("Tags"))
    } catch (expectedForDamagedArchives: ZimFormatException) {
        false
    } catch (expectedOnceTheScreenClosedTheFile: IOException) {
        false
    }
