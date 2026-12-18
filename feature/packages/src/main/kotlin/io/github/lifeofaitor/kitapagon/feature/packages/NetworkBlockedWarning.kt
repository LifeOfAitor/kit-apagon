package io.github.lifeofaitor.kitapagon.feature.packages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.Notice
import io.github.lifeofaitor.kitapagon.core.ui.component.NoticeKind
import io.github.lifeofaitor.kitapagon.core.ui.component.SecondaryButton
import io.github.lifeofaitor.kitapagon.core.ui.system.openAppSettings
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing

/** Explains that the phone blocks the network for the app, and opens the settings where it is allowed. */
@Composable
internal fun NetworkBlockedWarning() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Notice(stringResource(R.string.network_blocked), NoticeKind.WARNING)
        SecondaryButton(stringResource(R.string.network_blocked_open_settings), onClick = { openAppSettings(context) })
    }
}
