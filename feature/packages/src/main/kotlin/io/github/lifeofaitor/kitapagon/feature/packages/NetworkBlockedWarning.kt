package io.github.lifeofaitor.kitapagon.feature.packages

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.lifeofaitor.kitapagon.core.ui.component.Notice
import io.github.lifeofaitor.kitapagon.core.ui.component.NoticeKind
import io.github.lifeofaitor.kitapagon.core.ui.theme.Spacing
import io.github.lifeofaitor.kitapagon.core.ui.theme.TouchTargets

/** Explains that the phone blocks the network for the app, and opens the settings where it is allowed. */
@Composable
internal fun NetworkBlockedWarning() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Notice(stringResource(R.string.network_blocked), NoticeKind.WARNING)
        Button(onClick = { openAppSettings(context) }, modifier = Modifier.heightIn(min = TouchTargets.minimum)) {
            Text(stringResource(R.string.network_blocked_open_settings))
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    try {
        context.startActivity(intent)
    } catch (expectedOnSystemsWithoutThatScreen: ActivityNotFoundException) {
        // The warning already says where the setting is; the button is only a shortcut.
    }
}
