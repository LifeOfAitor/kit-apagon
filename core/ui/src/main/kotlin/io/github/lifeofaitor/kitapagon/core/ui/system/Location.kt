package io.github.lifeofaitor.kitapagon.core.ui.system

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.core.location.LocationManagerCompat

/** Whether the location switch of the phone is on, whatever the permissions of the app. */
fun isLocationOn(context: Context): Boolean =
    context.getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) == true

/** Whether the location switch of the phone is on, kept up to date while the screen is shown. */
@Composable
fun rememberLocationOn(): State<Boolean> = rememberSystemSwitch(LocationManager.MODE_CHANGED_ACTION, ::isLocationOn)

/** The app cannot switch the location on: without Google Play services, only the settings can. */
fun openLocationSettings(context: Context) = openSettings(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
