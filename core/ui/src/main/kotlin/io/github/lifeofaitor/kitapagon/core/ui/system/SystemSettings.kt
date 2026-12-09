package io.github.lifeofaitor.kitapagon.core.ui.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Opens a screen of the system settings. A phone without that screen gets the general settings, and one without even
 * those gets nothing: the text next to the button always says which setting to change.
 */
fun openSettings(
    context: Context,
    screen: Intent,
) {
    if (!startIfPossible(context, screen)) startIfPossible(context, Intent(Settings.ACTION_SETTINGS))
}

/** Opens the settings of this app, where its permissions and its access to the network are given. */
fun openAppSettings(context: Context) {
    val packageUri = Uri.fromParts("package", context.packageName, null)
    openSettings(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
}

private fun startIfPossible(
    context: Context,
    intent: Intent,
): Boolean =
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (expectedOnPhonesWithoutThatScreen: ActivityNotFoundException) {
        false
    }
