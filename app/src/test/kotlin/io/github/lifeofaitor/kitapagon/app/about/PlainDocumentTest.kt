package io.github.lifeofaitor.kitapagon.app.about

import io.github.lifeofaitor.kitapagon.app.about.DocumentBlock.Bullet
import io.github.lifeofaitor.kitapagon.app.about.DocumentBlock.Heading
import io.github.lifeofaitor.kitapagon.app.about.DocumentBlock.Paragraph
import io.github.lifeofaitor.kitapagon.app.about.DocumentBlock.Title
import org.junit.Assert.assertEquals
import org.junit.Test

class PlainDocumentTest {
    @Test
    fun splitsTitleHeadingsListsAndParagraphs() {
        val text =
            """
            # Política de privacidad

            Versión del 29 de noviembre de 2026.

            ## En resumen

            - Sin cuentas.
            - Sin rastreo.
            Un párrafo que sigue
            en otra línea.
            """.trimIndent()

        assertEquals(
            listOf(
                Title("Política de privacidad"),
                Paragraph("Versión del 29 de noviembre de 2026."),
                Heading("En resumen"),
                Bullet("Sin cuentas."),
                Bullet("Sin rastreo."),
                Paragraph("Un párrafo que sigue en otra línea."),
            ),
            PlainDocument.blocksOf(text),
        )
    }

    @Test
    fun aTextWithoutMarksIsAListOfParagraphs() {
        assertEquals(
            listOf(Paragraph("GNU GENERAL PUBLIC LICENSE Version 3"), Paragraph("Preamble")),
            PlainDocument.blocksOf("  GNU GENERAL PUBLIC LICENSE\n  Version 3\n\n\n  Preamble\n"),
        )
        assertEquals(emptyList<DocumentBlock>(), PlainDocument.blocksOf("\n\n"))
    }
}
