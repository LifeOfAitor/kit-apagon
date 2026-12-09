package io.github.lifeofaitor.kitapagon.feature.map

import io.github.lifeofaitor.kitapagon.core.packageformat.GeographicBounds

/** What the map says about where the phone is (decision 0025). */
internal sealed interface WhereIAm {
    data object Off : WhereIAm

    data object PermissionMissing : WhereIAm

    /** Android 12 lets people grant only the approximate location, kilometres off: useless on the map of a town. */
    data object OnlyApproximate : WhereIAm

    data object LocationSwitchedOff : WhereIAm

    data object Searching : WhereIAm

    data class Found(
        val position: MyPosition,
        val isOnTheMap: Boolean,
    ) : WhereIAm

    companion object {
        fun of(
            isOn: Boolean,
            permission: LocationPermission,
            isLocationOn: Boolean,
            position: MyPosition?,
            mapArea: GeographicBounds,
        ): WhereIAm =
            when {
                !isOn -> Off
                permission == LocationPermission.NONE -> PermissionMissing
                permission == LocationPermission.APPROXIMATE -> OnlyApproximate
                !isLocationOn -> LocationSwitchedOff
                position == null -> Searching
                else -> Found(position, position.point in mapArea)
            }
    }
}

/** How much of the location of the phone the app may read. */
internal enum class LocationPermission { NONE, APPROXIMATE, PRECISE }
