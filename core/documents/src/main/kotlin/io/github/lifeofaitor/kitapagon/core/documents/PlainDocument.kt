package io.github.lifeofaitor.kitapagon.core.documents

/** A piece of a document such as the privacy policy, shown as plain text with headings and lists. */
sealed interface DocumentBlock {
    val text: String

    data class Title(
        override val text: String,
    ) : DocumentBlock

    data class Heading(
        override val text: String,
    ) : DocumentBlock

    data class Bullet(
        override val text: String,
    ) : DocumentBlock

    data class Paragraph(
        override val text: String,
    ) : DocumentBlock
}

/**
 * Splits a text written with the few marks the documents of the app use: "# " for the title, "## " for
 * headings and "- " for list items. Lines of the same paragraph are joined, as in Markdown, and a blank
 * line ends it. Long texts, such as the license, are shown piece by piece so a modest phone keeps up.
 */
object PlainDocument {
    fun blocksOf(text: String): List<DocumentBlock> {
        val blocks = mutableListOf<DocumentBlock>()
        val paragraph = StringBuilder()

        fun endParagraph() {
            if (paragraph.isNotEmpty()) blocks += DocumentBlock.Paragraph(paragraph.toString())
            paragraph.clear()
        }
        text.lineSequence().map { it.trim() }.forEach { line ->
            val marked = markedBlockOf(line)
            when {
                line.isEmpty() -> {
                    endParagraph()
                }

                marked != null -> {
                    endParagraph()
                    blocks += marked
                }

                else -> {
                    paragraph.append(if (paragraph.isEmpty()) line else " $line")
                }
            }
        }
        endParagraph()
        return blocks
    }

    private fun markedBlockOf(line: String): DocumentBlock? =
        when {
            line.startsWith("## ") -> DocumentBlock.Heading(line.removePrefix("## "))
            line.startsWith("# ") -> DocumentBlock.Title(line.removePrefix("# "))
            line.startsWith("- ") -> DocumentBlock.Bullet(line.removePrefix("- "))
            else -> null
        }
}
