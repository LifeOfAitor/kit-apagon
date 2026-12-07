package io.github.lifeofaitor.kitapagon.feature.mesh

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.location.LocationManagerCompat
import io.github.lifeofaitor.kitapagon.core.ui.system.openSettings

/**
 * Up to Android 11 a Bluetooth search finds no phone while the location of the phone is switched off, although the
 * app never reads where it is (decision 0020). Android does not say so: the search simply stays empty.
 */
internal fun isLocationOn(context: Context): Boolean =
    context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) == true

/** Whether the search is missing the location, kept up to date; from Android 12 it never is. */
@Composable
internal fun rememberLocationOffForTheSearch(sdkInt: Int): Boolean {
    val isLocationOn by rememberSystemSwitch(LocationManager.MODE_CHANGED_ACTION, ::isLocationOn)
    return MeshPermissions.asksForLocation(sdkInt) && !isLocationOn
}

/** The app cannot switch the location on: without Google Play services, only the settings can. */
internal fun openLocationSettings(context: Context) =
    openSettings(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
