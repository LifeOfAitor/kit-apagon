package io.github.lifeofaitor.kitapagon.feature.wikipedia

/** Styles the app adds at the end of the head of each page of the archive. A page without a head stays as it is. */
internal object ArticleStyles {
    private const val END_OF_HEAD = "</head>"

    // mwoffliner hides the title of the main page, as Wikipedia hides that of its own. The main page of the essential
    // Wikipedia is an article like the rest, "Primeros auxilios", and it showed without its title.
    const val TITLE_SHOWN = "<style id=\"title-shown\">#firstHeading{display:block!important}</style>"

    fun addedTo(
        page: ByteArray,
        styles: String,
    ): ByteArray {
        // ISO-8859-1 gives one character per byte, so the position is the same in the bytes, whatever the charset.
        val endOfHead = String(page, Charsets.ISO_8859_1).indexOf(END_OF_HEAD)
        if (endOfHead < 0) return page
        return page.copyOfRange(0, endOfHead) + styles.toByteArray(Charsets.US_ASCII) +
            page.copyOfRange(endOfHead, page.size)
    }
}
