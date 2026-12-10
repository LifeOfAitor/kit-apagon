package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import kotlin.math.roundToInt

/** The "Dónde estoy" button over the map and, while it is on, how the search goes. */
@Composable
internal fun MyPositionPanel(
    whereIAm: WhereIAm,
    municipalityName: String,
    actions: MyPositionActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        horizontalAlignment = Alignment.End,
    ) {
        Button(onClick = actions.onWhereIAm, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
            Text(stringResource(R.string.my_position_where_am_i))
        }
        if (whereIAm != WhereIAm.Off) MyPositionStatus(whereIAm, municipalityName, actions)
    }
}

/** What the person can do about the position of the phone. */
internal data class MyPositionActions(
    /** Shows the position and centres the map on it, asking for the permission first if needed. */
    val onWhereIAm: () -> Unit,
    val onTurnOff: () -> Unit,
    val onOpenLocationSettings: () -> Unit,
    val onOpenAppSettings: () -> Unit,
)

@Composable
private fun MyPositionStatus(
    whereIAm: WhereIAm,
    municipalityName: String,
    actions: MyPositionActions,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = STATUS_ELEVATION,
    ) {
        Column(modifier = Modifier.padding(start = Spacing.medium, top = Spacing.medium, end = Spacing.small)) {
            Text(messageOf(whereIAm, municipalityName), style = MaterialTheme.typography.bodyMedium)
            Row(modifier = Modifier.align(Alignment.End)) {
                SettingsButtonFor(whereIAm, actions)
                TextButton(onClick = actions.onTurnOff, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
                    Text(stringResource(R.string.my_position_turn_off))
                }
            }
        }
    }
}

@Composable
private fun messageOf(
    whereIAm: WhereIAm,
    municipalityName: String,
): String =
    when (whereIAm) {
        // Never shown: while off, the panel has only the button.
        WhereIAm.Off -> {
            ""
        }

        is WhereIAm.Searching -> {
            searchingMessageOf(whereIAm)
        }

        WhereIAm.PermissionMissing -> {
            stringResource(R.string.my_position_permission_missing)
        }

        WhereIAm.OnlyApproximate -> {
            stringResource(R.string.my_position_only_approximate)
        }

        WhereIAm.LocationSwitchedOff -> {
            stringResource(R.string.my_position_location_off)
        }

        is WhereIAm.Found -> {
            if (whereIAm.isOnTheMap) {
                stringResource(R.string.my_position_found, whereIAm.position.accuracyMeters.roundToInt())
            } else {
                stringResource(R.string.my_position_outside_the_map, municipalityName)
            }
        }
    }

@Composable
private fun searchingMessageOf(searching: WhereIAm.Searching): String {
    val satellites = searching.satellitesHeard
    return when {
        satellites > 0 -> pluralStringResource(R.plurals.my_position_searching_with_satellites, satellites, satellites)
        searching.isTakingLong -> stringResource(R.string.my_position_no_satellites)
        else -> stringResource(R.string.my_position_searching)
    }
}

@Composable
private fun SettingsButtonFor(
    whereIAm: WhereIAm,
    actions: MyPositionActions,
) {
    val (label, onClick) =
        when (whereIAm) {
            WhereIAm.LocationSwitchedOff -> {
                R.string.my_position_open_location_settings to
                    actions.onOpenLocationSettings
            }

            WhereIAm.PermissionMissing, WhereIAm.OnlyApproximate -> {
                R.string.my_position_open_app_settings to
                    actions.onOpenAppSettings
            }

            else -> {
                return
            }
        }
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
        Text(stringResource(label))
    }
}

private val STATUS_ELEVATION = 2.dp
