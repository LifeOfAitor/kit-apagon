package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lifeofaitor.kitapagon.core.language.readableSizeOf
import io.github.lifeofaitor.kitapagon.core.ui.component.ItemCard
import io.github.lifeofaitor.kitapagon.core.ui.component.PanelList
import io.github.lifeofaitor.kitapagon.core.ui.component.PrimaryButton
import io.github.lifeofaitor.kitapagon.core.ui.component.QuietButton
import io.github.lifeofaitor.kitapagon.core.ui.component.SecondaryButton
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.language.longDateOf
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

@Composable
fun MyMunicipalitiesScreen(
    viewModel: MyMunicipalitiesViewModel,
    onShown: () -> Unit,
    onAddMunicipality: () -> Unit,
    networkAccess: NetworkAccess,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isNetworkBlocked by networkAccess.isBlocked.collectAsStateWithLifecycle(initialValue = false)
    val actions =
        MyMunicipalitiesActions(
            onShow = { municipality ->
                viewModel.show(municipality)
                onShown()
            },
            onAskToDelete = viewModel::askToDelete,
            onConfirmDeletion = viewModel::confirmDeletion,
            onCancelDeletion = viewModel::cancelDeletion,
            onAddMunicipality = onAddMunicipality,
        )
    MyMunicipalitiesContent(state, actions, modifier, isNetworkBlocked)
}

/** Everything the person can do on the list of municipalities. */
internal data class MyMunicipalitiesActions(
    val onShow: (InstalledMunicipality) -> Unit,
    val onAskToDelete: (InstalledMunicipality) -> Unit,
    val onConfirmDeletion: () -> Unit,
    val onCancelDeletion: () -> Unit,
    val onAddMunicipality: () -> Unit,
)

@Composable
internal fun MyMunicipalitiesContent(
    state: MyMunicipalitiesState,
    actions: MyMunicipalitiesActions,
    modifier: Modifier = Modifier,
    isNetworkBlocked: Boolean = false,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        // One list that scrolls as a whole, so that sideways or with large text the buttons never squeeze it.
        PanelList(Modifier.safeDrawingPadding(), spacing = Spacing.medium) {
            item { SectionTitle(stringResource(R.string.my_municipalities_title)) }
            if (isNetworkBlocked) item { NetworkBlockedWarning() }
            if (state.deletionFailed) {
                item {
                    Text(
                        stringResource(R.string.my_municipalities_delete_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            item {
                PrimaryButton(
                    stringResource(R.string.my_municipalities_add),
                    actions.onAddMunicipality,
                    Modifier.fillMaxWidth(),
                )
            }
            municipalities(state.municipalities, actions)
        }
    }
    state.pendingDeletion?.let { DeletionDialog(it, isTheOnlyMap = state.municipalities?.size == 1, actions) }
}

// While the list is read, when there is none, and the list.
private fun LazyListScope.municipalities(
    municipalities: List<InstalledMunicipality>?,
    actions: MyMunicipalitiesActions,
) {
    when (municipalities) {
        null -> {
            item { Column { Waiting(stringResource(R.string.my_municipalities_loading)) } }
        }

        emptyList<InstalledMunicipality>() -> {
            item { Text(stringResource(R.string.my_municipalities_empty)) }
        }

        else -> {
            items(municipalities, key = { it.id.value }) { municipality -> MunicipalityRow(municipality, actions) }
        }
    }
}

@Composable
private fun MunicipalityRow(
    municipality: InstalledMunicipality,
    actions: MyMunicipalitiesActions,
) {
    ItemCard {
        Text(municipality.name, style = MaterialTheme.typography.titleMedium)
        Text(
            listOfNotNull(municipality.provinceName, readableSizeOf(municipality.sizeBytes)).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        municipality.dataVersion?.let { longDateOf(it) }?.let { date ->
            Text(
                stringResource(R.string.my_municipalities_data_date, date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RowActions(municipality, actions)
    }
}

// The municipality on the map says so; the others offer to show it. Any of them can be deleted.
@Composable
private fun RowActions(
    municipality: InstalledMunicipality,
    actions: MyMunicipalitiesActions,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        if (municipality.isShown) {
            Text(
                stringResource(R.string.my_municipalities_shown),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        } else {
            SecondaryButton(
                stringResource(R.string.my_municipalities_show),
                onClick = { actions.onShow(municipality) },
                modifier = Modifier.weight(1f),
            )
        }
        QuietButton(
            stringResource(R.string.my_municipalities_delete),
            onClick = { actions.onAskToDelete(municipality) },
            isDestructive = true,
        )
    }
}

// Without a connection, deleting the only map leaves the person without any map during a blackout.
@Composable
private fun DeletionDialog(
    municipality: InstalledMunicipality,
    isTheOnlyMap: Boolean,
    actions: MyMunicipalitiesActions,
) {
    val warning =
        if (isTheOnlyMap) {
            R.string.my_municipalities_delete_only_map_text
        } else {
            R.string.my_municipalities_delete_text
        }
    AlertDialog(
        onDismissRequest = actions.onCancelDeletion,
        title = { Text(stringResource(R.string.my_municipalities_delete_title, municipality.name)) },
        text = { Text(stringResource(warning, readableSizeOf(municipality.sizeBytes))) },
        confirmButton = {
            QuietButton(
                stringResource(R.string.my_municipalities_delete),
                actions.onConfirmDeletion,
                isDestructive = true,
            )
        },
        dismissButton = {
            QuietButton(stringResource(R.string.my_municipalities_cancel), actions.onCancelDeletion)
        },
    )
}
