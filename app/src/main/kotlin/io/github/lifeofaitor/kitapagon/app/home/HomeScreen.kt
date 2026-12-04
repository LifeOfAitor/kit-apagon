package io.github.lifeofaitor.kitapagon.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.lifeofaitor.kitapagon.app.R
import io.github.lifeofaitor.kitapagon.app.navigation.HomeNavigation
import io.github.lifeofaitor.kitapagon.core.ui.component.EmergencyNumberNotice
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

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
            HomeButton(stringResource(R.string.home_open_guide), onClick = navigation.onOpenGuide)
            HomeButton(stringResource(R.string.home_open_map), onClick = navigation.onOpenMap)
            HomeButton(stringResource(R.string.home_open_mesh), onClick = navigation.onOpenMesh)
            HomeButton(stringResource(R.string.home_open_wikipedia), onClick = navigation.onOpenWikipedia)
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
        Text(stringResource(R.string.home_open_updates))
    }
}

@Composable
private fun HomeButton(
    label: String,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TouchTargets.minimum),
    ) {
        Text(text = label)
    }
}
