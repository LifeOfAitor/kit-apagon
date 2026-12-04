package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.ui.text.spanishLongDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

@Composable
fun UpdatesScreen(
    viewModel: UpdatesViewModel,
    networkAccess: NetworkAccess,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updates by viewModel.municipalityUpdatesState.collectAsStateWithLifecycle()
    val isNetworkBlocked by networkAccess.isBlocked.collectAsStateWithLifecycle(initialValue = false)
    val actions =
        UpdatesActions(
            onCheckForUpdates = viewModel::checkForUpdates,
            onUpdate = viewModel::update,
            onUpdateEssentialWikipedia = viewModel::updateEssentialWikipedia,
        )
    UpdatesContent(state, updates, actions, modifier, isNetworkBlocked)
}

/** Everything the person can do on the screen of updates. */
internal data class UpdatesActions(
    val onCheckForUpdates: () -> Unit,
    val onUpdate: (InstalledMunicipality) -> Unit,
    val onUpdateEssentialWikipedia: () -> Unit,
)

@Composable
internal fun UpdatesContent(
    state: UpdatesScreenState,
    updates: UpdatesState,
    actions: UpdatesActions,
    modifier: Modifier = Modifier,
    isNetworkBlocked: Boolean = false,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            item {
                Text(
                    stringResource(R.string.updates_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            item { Text(stringResource(R.string.updates_explanation)) }
            if (isNetworkBlocked) item { NetworkBlockedWarning() }
            item { UpdatesHeader(updates, state.municipalities.orEmpty(), actions.onCheckForUpdates) }
            // Before the first search there is nothing to say about it.
            if (state.essentialWikipedia != EssentialWikipediaStatus.NotCompared) {
                item { EssentialWikipediaRow(state.essentialWikipedia, actions.onUpdateEssentialWikipedia) }
            }
            municipalities(state.municipalities, updates, actions.onUpdate)
        }
    }
}

// Nothing while they are read; a line when there are none.
private fun LazyListScope.municipalities(
    municipalities: List<InstalledMunicipality>?,
    updates: UpdatesState,
    onUpdate: (InstalledMunicipality) -> Unit,
) {
    if (municipalities?.isEmpty() == true) {
        item { Text(stringResource(R.string.updates_no_municipalities)) }
    }
    items(municipalities.orEmpty(), key = { it.id.value }) { municipality ->
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            HorizontalDivider()
            Text(municipality.name, style = MaterialTheme.typography.titleMedium)
            municipality.dataVersion?.let(::spanishLongDateOf)?.let { date ->
                Text(
                    stringResource(R.string.my_municipalities_data_date, date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MunicipalityUpdateRow(municipality, updates, onUpdate)
        }
    }
}
