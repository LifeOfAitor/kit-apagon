package io.github.lifeofaitor.kitapagon.app.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.app.R
import io.github.lifeofaitor.kitapagon.app.navigation.HomeNavigation
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberNotice
import io.github.lifeofaitor.kitapagon.core.ui.component.NavigationRow
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets
import io.github.lifeofaitor.kitapagon.core.ui.R as CoreUiR

@Composable
fun HomeScreen(
    isDialerUnavailable: Boolean,
    onCallEmergencyNumber: () -> Unit,
    navigation: HomeNavigation,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            HomeHeader(navigation.onOpenAbout)
            EmergencyNumberNotice(
                onCallEmergencyNumber = onCallEmergencyNumber,
                isDialerUnavailable = isDialerUnavailable,
            )
            HomeDestinations(navigation)
            UpdatesLink(navigation.onOpenUpdates)
        }
    }
}

// The legal notices, the licenses and the privacy policy are one touch away, in a corner (decision 0018).
@Composable
private fun HomeHeader(onOpenAbout: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        TextButton(onClick = onOpenAbout, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
            Text(stringResource(R.string.home_open_about))
        }
    }
    Text(
        text = stringResource(R.string.home_description),
        style = MaterialTheme.typography.bodyLarge,
    )
}

// Updating needs a connection, which a blackout takes away, so it goes after everything that works without one.
@Composable
private fun UpdatesLink(onOpenUpdates: () -> Unit) {
    TextButton(
        onClick = onOpenUpdates,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum),
    ) {
        Icon(painterResource(CoreUiR.drawable.icon_sync), contentDescription = null)
        Spacer(Modifier.width(Spacing.small))
        Text(stringResource(R.string.home_open_updates))
    }
}

// What works without a connection, each with what it holds, so the person knows where to go before opening it.
@Composable
private fun HomeDestinations(navigation: HomeNavigation) {
    val reading = navigation.reading
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        HomeRow(
            R.string.home_open_guide,
            R.string.home_guide_summary,
            CoreUiR.drawable.icon_checklist,
            reading.onOpenGuide,
        )
        HomeRow(R.string.home_open_map, R.string.home_map_summary, CoreUiR.drawable.icon_map, navigation.onOpenMap)
        HomeRow(
            R.string.home_open_battery_tips,
            R.string.home_battery_tips_summary,
            CoreUiR.drawable.icon_battery,
            reading.onOpenBatteryTips,
        )
        HomeRow(R.string.home_open_mesh, R.string.home_mesh_summary, CoreUiR.drawable.icon_forum, navigation.onOpenMesh)
        HomeRow(
            R.string.home_open_wikipedia,
            R.string.home_wikipedia_summary,
            CoreUiR.drawable.icon_menu_book,
            reading.onOpenWikipedia,
        )
    }
}

@Composable
private fun HomeRow(
    @StringRes title: Int,
    @StringRes summary: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    NavigationRow(title = stringResource(title), summary = stringResource(summary), icon = icon, onClick = onClick)
}
