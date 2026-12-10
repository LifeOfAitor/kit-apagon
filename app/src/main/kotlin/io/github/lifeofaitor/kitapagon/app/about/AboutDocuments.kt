package io.github.lifeofaitor.kitapagon.app.about

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.core.documents.DocumentBlock
import io.github.lifeofaitor.kitapagon.core.documents.PlainDocument
import io.github.lifeofaitor.kitapagon.core.ui.component.DocumentList
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.component.loadedItems
import io.github.lifeofaitor.kitapagon.core.ui.component.rememberLoaded
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

@Composable
internal fun LoadedDocument(
    title: String,
    read: () -> String,
) {
    val document by rememberLoaded { PlainDocument.blocksOf(read()) }
    DocumentList(document) {
        item { SectionTitle(title) }
        loadedItems(document) { blocks -> items(blocks) { DocumentBlockText(it) } }
    }
}

@Composable
private fun DocumentBlockText(block: DocumentBlock) {
    when (block) {
        is DocumentBlock.Title -> {
            Text(block.text, style = MaterialTheme.typography.titleLarge)
        }

        is DocumentBlock.Heading -> {
            Text(
                block.text,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }.padding(top = Spacing.medium),
            )
        }

        is DocumentBlock.Bullet -> {
            Text("• ${block.text}", modifier = Modifier.padding(start = Spacing.small, top = Spacing.small))
        }

        is DocumentBlock.Paragraph -> {
            Text(block.text, modifier = Modifier.padding(top = Spacing.small))
        }
    }
}
