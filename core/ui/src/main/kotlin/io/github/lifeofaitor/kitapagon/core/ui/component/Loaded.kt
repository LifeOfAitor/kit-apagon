package io.github.lifeofaitor.kitapagon.core.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.core.ui.R
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** What a text read from the app looks like while it is read, once read, or if it could not be read. */
sealed interface Loaded<out T> {
    data object Loading : Loaded<Nothing>

    data class Ready<T>(
        val value: T,
    ) : Loaded<T>

    data object Unavailable : Loaded<Nothing>
}

/**
 * Reads a text that the app carries away from the main thread. The texts are part of the app, so failing
 * to read one is unexpected; the screen says so instead of closing.
 */
@Composable
fun <T> rememberLoaded(read: () -> T): State<Loaded<T>> =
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

/**
 * A long text shown piece by piece, so a modest phone keeps up. The list is made once [texts] are read: when Android
 * brings the app back after closing it, they are read again, and while they are read the list is too short for the
 * position it had.
 */
@Composable
fun DocumentList(
    vararg texts: Loaded<*>,
    content: LazyListScope.() -> Unit,
) {
    key(texts.none { it is Loaded.Loading }) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(Spacing.medium),
            content = content,
        )
    }
}

/** The pieces of a text once read, or a line that says it is being read or could not be read. */
fun <T> LazyListScope.loadedItems(
    loaded: Loaded<T>,
    content: LazyListScope.(T) -> Unit,
) {
    when (loaded) {
        Loaded.Loading -> {
            item { Text(stringResource(R.string.text_loading)) }
        }

        Loaded.Unavailable -> {
            item { Text(stringResource(R.string.text_unavailable), color = MaterialTheme.colorScheme.error) }
        }

        is Loaded.Ready -> {
            content(loaded.value)
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
}
