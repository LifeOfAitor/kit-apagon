package io.github.lifeofaitor.kitapagon.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** Without OpenGL ES 3.0 the map would stay blank, so the phone explains why and points to the list. */
@Composable
internal fun MapIfThePhoneCanDrawIt(
    canDrawMap: Boolean,
    onShowList: () -> Unit,
    map: @Composable () -> Unit,
) {
    if (canDrawMap) map() else MapUnavailable(onShowList)
}

@Composable
private fun MapUnavailable(onShowList: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = stringResource(R.string.map_cannot_draw), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onShowList, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
            Text(stringResource(R.string.map_show_list))
        }
    }
}
