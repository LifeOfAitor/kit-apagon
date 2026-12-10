package io.github.lifeofaitor.kitapagon.feature.map

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds
import io.github.lifeofaitor.kitapagon.core.packageformat.Place
import io.github.lifeofaitor.kitapagon.core.ui.system.openAppSettings
import io.github.lifeofaitor.kitapagon.core.ui.system.openLocationSettings
import io.github.lifeofaitor.kitapagon.core.ui.system.rememberLocationOn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlin.time.Duration.Companion.minutes

/** The map with the position of the phone, which is searched for only while the map is on the screen. */
@Composable
internal fun MapWithMyPosition(
    state: MapScreenState.Ready,
    selectedPlace: Place?,
    switch: MyPositionSwitch,
    onPlaceTapped: (Place) -> Unit,
) {
    val whereIAm = rememberWhereIAm(switch.isOn, state.bounds)
    KeepTheScreenOn(whereIAm.keepsTheScreenOn)
    val found = whereIAm as? WhereIAm.Found
    Box(modifier = Modifier.fillMaxSize()) {
        OfflineMap(
            state = state,
            selectedPlace = selectedPlace,
            onPlaceTapped = onPlaceTapped,
            myPosition =
                MyPositionOnTheMap(
                    found?.position,
                    switch.isCentreWanted && found?.isOnTheMap == true,
                    switch::centred,
                ),
        )
        MyPositionPanel(
            whereIAm = whereIAm,
            municipalityName = state.name,
            actions = rememberMyPositionActions(switch),
            modifier = Modifier.align(Alignment.TopEnd).fillMaxWidth(),
        )
    }
}

/** A tap on "Dónde estoy" asks for the permission while the app lacks the precise location, then turns it on. */
@Composable
private fun rememberMyPositionActions(switch: MyPositionSwitch): MyPositionActions {
    val context = LocalContext.current
    val askForPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            switch.turnOnAndCentre()
        }
    return MyPositionActions(
        onWhereIAm = {
            if (DevicePositions.permissionOf(context) == LocationPermission.PRECISE) {
                switch.turnOnAndCentre()
            } else {
                askForPermission.launch(LOCATION_PERMISSIONS)
            }
        },
        onTurnOff = switch::turnOff,
        onOpenLocationSettings = { openLocationSettings(context) },
        onOpenAppSettings = { openAppSettings(context) },
    )
}

/**
 * Follows the switch, the permission and the location of the phone. The permission is read again each time the
 * screen comes back, because the person may have changed it in the settings.
 */
@Composable
internal fun rememberWhereIAm(
    isOn: Boolean,
    mapArea: GeographicBounds,
): WhereIAm {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val permission = remember(isOn, lifecycleState) { DevicePositions.permissionOf(context) }
    val isLocationOn by rememberLocationOn()
    val isSearching = isOn && permission == LocationPermission.PRECISE && isLocationOn
    val searches = remember(isSearching) { if (isSearching) searchWith(context) else flowOf(Search.NOTHING_YET) }
    val search by searches.collectAsStateWithLifecycle(initialValue = Search.NOTHING_YET)
    return WhereIAm.of(isOn, permission, isLocationOn, search, mapArea)
}

// Each search starts with nothing, so the screen never shows what an earlier one found.
private fun searchWith(context: Context): Flow<Search> =
    combine(
        DevicePositions.bestOf(context).onStart<MyPosition?> { emit(null) },
        DevicePositions.satellitesHeardBy(context).onStart { emit(0) },
        flow {
            emit(false)
            delay(LONG_SEARCH)
            emit(true)
        },
    ) { position, satellitesHeard, isTakingLong -> Search(position, satellitesHeard, isTakingLong) }

// Out in the open, a GPS without help from the network usually has a first position well before this; under a roof
// it may never have one, and the screen should not stay on for nothing.
private val LONG_SEARCH = 2.minutes

// Android 12 and later require asking for both together; the person may then grant only the approximate one.
private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
