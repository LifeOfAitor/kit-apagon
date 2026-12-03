package io.github.lifeofaitor.kitapagon.feature.wikipedia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/**
 * The optional packages of the Wikipedia (decision 0022): the ones on the phone, which can be deleted, and the ones the
 * signed index offers, by collection and flavour, with the state of each download.
 */
@Composable
fun WikipediaPackagesScreen(
    viewModel: WikipediaPackagesViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.safeDrawingPadding().padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            item { Heading(stringResource(R.string.wikipedia_packages_title)) }
            item { Notice() }
            installed(state.installed, viewModel)
            available(state, viewModel)
        }
    }
    state.choice?.let { DownloadDialog(it, state.volumes, viewModel) }
    state.deletion?.let { DeleteDialog(it, viewModel) }
}

private fun LazyListScope.installed(
    installed: List<InstalledWikipediaPackage>,
    viewModel: WikipediaPackagesViewModel,
) {
    if (installed.isEmpty()) return
    item { Heading(stringResource(R.string.wikipedia_packages_installed)) }
    items(installed, key = { it.file.path }) { found ->
        PackageLine(
            title = found.collection.title,
            description = "${descriptionOf(found.collection)} · ${placeOf(found.volumeId)}",
        ) {
            OutlinedButton(
                onClick = { viewModel.askToDelete(found) },
                modifier = Modifier.heightIn(min = TouchTargets.minimum),
            ) {
                Text(stringResource(R.string.wikipedia_package_delete))
            }
        }
    }
}

private fun LazyListScope.available(
    state: WikipediaPackagesState,
    viewModel: WikipediaPackagesViewModel,
) {
    item { Heading(stringResource(R.string.wikipedia_packages_available)) }
    when (val catalogue = state.catalogue) {
        CatalogueState.Loading -> {
            item { Text(stringResource(R.string.wikipedia_packages_loading)) }
        }

        CatalogueState.Unavailable -> {
            item { Unavailable(viewModel::loadCatalogue) }
        }

        is CatalogueState.Ready -> {
            val installedNames = state.installed.map { it.file.name }.toSet()
            catalogue.topics.forEach { topic ->
                item {
                    Text(
                        topic.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                items(topic.collections, key = { it.file.url }) { collection ->
                    val name = WikipediaPackageStorage.fileNameOf(collection)
                    PackageLine(title = null, description = descriptionOf(collection)) {
                        DownloadStatus(collection, name in installedNames, state.downloads[name], viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun Unavailable(onRetry: () -> Unit) {
    Retry(stringResource(R.string.wikipedia_packages_unavailable), onRetry)
}

@Composable
private fun Notice() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Text(
            stringResource(R.string.wikipedia_packages_notice),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(Spacing.medium),
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        modifier =
            Modifier
                .padding(
                    top = Spacing.medium,
                ).semantics {
                    heading()
                },
    )
}
