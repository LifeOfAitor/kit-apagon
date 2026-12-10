package io.github.lifeofaitor.kitapagon.feature.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.GnssStatusCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.scan

/**
 * The position of the phone from the GPS, which works without any network, and from the location by network where
 * the phone has it, which may answer first. Nothing depends on Google Play services (decision 0025).
 */
internal object DevicePositions {
    // The location by network goes first in the list only because it is the cheaper one to ask.
    private val PROVIDERS = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)

    // Once a second is enough to follow someone walking.
    private const val UPDATE_INTERVAL_MILLIS = 1_000L
    private val REQUEST =
        LocationRequestCompat
            .Builder(UPDATE_INTERVAL_MILLIS)
            .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
            .build()

    // A position this recent is still where the phone is, so the map shows it while the radio warms up.
    private const val RECENT_ENOUGH_MILLIS = 60_000L
    private const val NANOS_PER_MILLI = 1_000_000L

    fun permissionOf(context: Context): LocationPermission =
        when {
            isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) -> LocationPermission.PRECISE
            isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION) -> LocationPermission.APPROXIMATE
            else -> LocationPermission.NONE
        }

    /**
     * The best position so far, as the readings arrive. The radio listens only while someone collects: stopping the
     * collection switches the GPS off.
     */
    fun bestOf(context: Context): Flow<MyPosition> =
        readingsOf(context)
            .scan<MyPosition, MyPosition?>(null) { shown, reading -> if (reading.replaces(shown)) reading else shown }
            .filterNotNull()
            .distinctUntilChanged()

    /**
     * How many satellites the GPS hears, each time it says so. It speaks only while a position is asked for, so this
     * goes with [bestOf]; a GPS that does not work, or a phone without one, never says anything.
     */
    fun satellitesHeardBy(context: Context): Flow<Int> =
        callbackFlow {
            val locationManager = context.getSystemService(LocationManager::class.java)
            val isAllowed =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            if (locationManager == null || !isAllowed) {
                close()
                return@callbackFlow
            }
            val callback =
                object : GnssStatusCompat.Callback() {
                    override fun onSatelliteStatusChanged(status: GnssStatusCompat) {
                        trySend(status.satellitesHeard())
                    }
                }
            try {
                val mainThread = ContextCompat.getMainExecutor(context)
                LocationManagerCompat.registerGnssStatusCallback(locationManager, mainThread, callback)
            } catch (expectedIfThePermissionIsTakenAway: SecurityException) {
                close()
            }
            awaitClose { LocationManagerCompat.unregisterGnssStatusCallback(locationManager, callback) }
        }.distinctUntilChanged()

    // The list also has the satellites the GPS only expects from its almanac; the ones it hears have a signal.
    private fun GnssStatusCompat.satellitesHeard(): Int = (0 until satelliteCount).count { getCn0DbHz(it) > 0f }

    private fun readingsOf(context: Context): Flow<MyPosition> =
        callbackFlow {
            val locationManager = context.getSystemService(LocationManager::class.java)
            val isAllowed =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            if (locationManager == null || !isAllowed) {
                close()
                return@callbackFlow
            }
            val listener = LocationListenerCompat { location -> location.toPositionOrNull()?.let(::trySend) }
            try {
                locationManager.tell(listener, PROVIDERS.filter(locationManager.allProviders::contains), context)
            } catch (expectedIfThePermissionIsTakenAway: SecurityException) {
                // Ends without an error: the screen reads the permission again and says what is missing.
                close()
            }
            awaitClose { LocationManagerCompat.removeUpdates(locationManager, listener) }
        }

    /** Tells [listener] the recent positions the phone already knows, then each new one from [providers]. */
    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun LocationManager.tell(
        listener: LocationListenerCompat,
        providers: List<String>,
        context: Context,
    ) {
        providers.mapNotNull(::getLastKnownLocation).filter(::isRecent).forEach(listener::onLocationChanged)
        val mainThread = ContextCompat.getMainExecutor(context)
        providers.forEach { provider ->
            LocationManagerCompat.requestLocationUpdates(this, provider, REQUEST, mainThread, listener)
        }
    }

    private fun isRecent(location: Location): Boolean =
        SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos <= RECENT_ENOUGH_MILLIS * NANOS_PER_MILLI

    private fun Location.toPositionOrNull(): MyPosition? {
        val point = GeographicPoint(latitude, longitude)
        if (!hasAccuracy() || !point.isValid) return null
        return MyPosition(point, accuracy, elapsedRealtimeNanos / NANOS_PER_MILLI)
    }

    private fun isGranted(
        context: Context,
        permission: String,
    ): Boolean = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
