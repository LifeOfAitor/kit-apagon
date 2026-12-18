package io.github.lifeofaitor.kitapagon.app.about

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.app.R
import io.github.lifeofaitor.kitapagon.core.ui.component.NavigationRow
import io.github.lifeofaitor.kitapagon.core.ui.component.PanelColumn
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/**
 * Version, legal notices of the app, privacy policy, data sources and the licenses of what the app
 * carries (decision 0018). Back returns from a section to the main list, and from it to the home screen.
 */
@Composable
fun AboutScreen(
    texts: AboutTexts,
    versionName: String,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable { mutableStateOf(AboutSection.MAIN) }
    BackHandler(enabled = section != AboutSection.MAIN) { section = AboutSection.MAIN }
    Surface(modifier = modifier.fillMaxSize()) {
        when (section) {
            AboutSection.MAIN -> AboutMain(versionName, onOpen = { section = it })
            AboutSection.PRIVACY -> LoadedDocument(stringResource(R.string.about_privacy), texts::privacyPolicy)
            AboutSection.APP_LICENSE -> LoadedDocument(stringResource(R.string.about_app_license), texts::appLicense)
            AboutSection.DATA_SOURCES -> DataSources()
            AboutSection.THIRD_PARTY -> ThirdPartyLicensesSection(texts)
        }
    }
}

@Composable
internal fun AboutMain(
    versionName: String,
    onOpen: (AboutSection) -> Unit,
) {
    PanelColumn {
        SectionTitle(stringResource(R.string.about_title))
        Text(stringResource(R.string.about_app_and_version, stringResource(R.string.app_name), versionName))
        Text(stringResource(R.string.about_legal_notice), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.about_source_code), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.about_contact), style = MaterialTheme.typography.bodyMedium)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            SectionRow(R.string.about_privacy) { onOpen(AboutSection.PRIVACY) }
            SectionRow(R.string.about_app_license) { onOpen(AboutSection.APP_LICENSE) }
            SectionRow(R.string.about_data_sources) { onOpen(AboutSection.DATA_SOURCES) }
            SectionRow(R.string.about_third_party) { onOpen(AboutSection.THIRD_PARTY) }
        }
    }
}

@Composable
private fun SectionRow(
    @StringRes title: Int,
    onClick: () -> Unit,
) {
    NavigationRow(title = stringResource(title), onClick = onClick)
}

@Composable
private fun DataSources() {
    PanelColumn {
        SectionTitle(stringResource(R.string.about_data_sources))
        Text(stringResource(R.string.about_data_openstreetmap))
        Text(stringResource(R.string.about_data_protomaps))
        Text(stringResource(R.string.about_data_ine))
        Text(stringResource(R.string.about_data_wikipedia))
    }
}
