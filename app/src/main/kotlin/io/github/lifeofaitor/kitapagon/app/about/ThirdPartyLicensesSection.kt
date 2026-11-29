package io.github.lifeofaitor.kitapagon.app.about

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.app.R
import io.github.lifeofaitor.kitapagon.core.documents.PlainDocument
import io.github.lifeofaitor.kitapagon.core.ui.component.DocumentList
import io.github.lifeofaitor.kitapagon.core.ui.component.Loaded
import io.github.lifeofaitor.kitapagon.core.ui.component.SectionTitle
import io.github.lifeofaitor.kitapagon.core.ui.component.loadedItems
import io.github.lifeofaitor.kitapagon.core.ui.component.rememberLoaded
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** The licenses of what the app carries, grouped; each one shows its components, notices and text. */
@Composable
internal fun ThirdPartyLicensesSection(texts: AboutTexts) {
    val components by rememberLoaded(texts::thirdPartyComponents)
    var openLicense by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = openLicense != null) { openLicense = null }
    when (val license = openLicense) {
        null -> LicensesList(components) { openLicense = it }
        else -> LicenseDetail(license, components, texts)
    }
}

@Composable
private fun LicensesList(
    components: Loaded<List<ThirdPartyComponent>>,
    onOpen: (String) -> Unit,
) {
    DocumentList {
        item { SectionTitle(stringResource(R.string.about_third_party)) }
        item {
            Text(
                stringResource(R.string.about_third_party_explanation),
                modifier = Modifier.padding(vertical = Spacing.small),
            )
        }
        loadedItems(components) { all ->
            val byLicense =
                all
                    .groupBy { it.licenseId }
                    .toSortedMap()
                    .entries
                    .toList()
            items(byLicense, key = { it.key }) { (licenseId, group) ->
                LicenseButton(licenseId, group.size) { onOpen(licenseId) }
            }
        }
    }
}

@Composable
private fun LicenseButton(
    licenseId: String,
    componentCount: Int,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = TouchTargets.minimum).padding(vertical = Spacing.small),
    ) { Text(pluralStringResource(R.plurals.about_license_components, componentCount, licenseId, componentCount)) }
}

@Composable
private fun LicenseDetail(
    licenseId: String,
    components: Loaded<List<ThirdPartyComponent>>,
    texts: AboutTexts,
) {
    val licenseText by rememberLoaded { PlainDocument.blocksOf(texts.licenseText(licenseId)) }
    DocumentList {
        item { SectionTitle(licenseId) }
        loadedItems(components) { all -> items(all.filter { it.licenseId == licenseId }) { ComponentText(it) } }
        item {
            Text(
                stringResource(R.string.about_license_text),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = Spacing.large),
            )
        }
        loadedItems(
            licenseText,
        ) { blocks -> items(blocks) { Text(it.text, modifier = Modifier.padding(top = Spacing.small)) } }
    }
}

@Composable
private fun ComponentText(component: ThirdPartyComponent) {
    Column(modifier = Modifier.padding(vertical = Spacing.small)) {
        Text(component.name, style = MaterialTheme.typography.titleSmall)
        component.coordinates?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        component.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
