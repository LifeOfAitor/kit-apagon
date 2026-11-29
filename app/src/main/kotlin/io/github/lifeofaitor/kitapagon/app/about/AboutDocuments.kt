package io.github.lifeofaitor.kitapagon.app.about

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.app.R
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

// The texts are part of the app, so failing to read one is unexpected; the screen says so instead of closing.
@Composable
internal fun <T> rememberLoaded(read: () -> T): State<Loaded<T>> =
    produceState<Loaded<T>>(Loaded.Loading) {
        value =
            withContext(Dispatchers.IO) {
                try {
                    Loaded.Ready(read())
                } catch (expectedOnlyIfTheBuildLeftTheTextOut: IOException) {
                    Loaded.Unavailable
                } catch (expectedOnlyIfTheBuildBrokeTheText: IllegalArgumentException) {
                    Loaded.Unavailable
                }
            }
    }

@Composable
internal fun LoadedDocument(
    title: String,
    read: () -> String,
) {
    val document by rememberLoaded { PlainDocument.blocksOf(read()) }
    DocumentList {
        item { SectionTitle(title) }
        loadedItems(document) { blocks -> items(blocks) { DocumentBlockText(it) } }
    }
}

@Composable
internal fun DocumentList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(Spacing.medium),
        content = content,
    )
}

internal fun <T> LazyListScope.loadedItems(
    loaded: Loaded<T>,
    content: LazyListScope.(T) -> Unit,
) {
    when (loaded) {
        Loaded.Loading -> {
            item { Text(stringResource(R.string.about_loading)) }
        }

        Loaded.Unavailable -> {
            item {
                Text(
                    stringResource(R.string.about_unavailable),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        is Loaded.Ready -> {
            content(loaded.value)
        }
    }
}

@Composable
internal fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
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
